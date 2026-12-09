package com.example.voidapp

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Base64
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.*
import org.json.JSONObject
import org.torproject.jni.TorService
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.TimeUnit

sealed class ConnStatus {
    data object Idle : ConnStatus()
    data object StartingTor : ConnStatus()
    data object Connecting : ConnStatus()
    data class Connected(val registered: Boolean) : ConnStatus()
    data class Failed(val message: String) : ConnStatus()

    val text: String
        get() = when (this) {
            is Idle -> "Не подключено"
            is StartingTor -> "Запуск Tor (может занять несколько минут)…"
            is Connecting -> "Подключение к серверу через Tor…"
            is Connected -> if (registered)
                "Сервер доступен. Аккаунт зарегистрирован"
            else
                "Сервер доступен, вход по подписи выполнен. Аккаунт ещё не зарегистрирован"
            is Failed -> "Ошибка: $message"
        }

    val isBusy: Boolean
        get() = this is StartingTor || this is Connecting
}

object ConnectionManager {
    const val DEFAULT_HOST = "4xauagakuls7cadi2rtzjge4smaxuc225x3fn5woxj3rtoktq7nieuyd.onion"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _status = MutableStateFlow<ConnStatus>(ConnStatus.Idle)
    val status: StateFlow<ConnStatus> = _status.asStateFlow()

    private val _log = MutableStateFlow<List<String>>(emptyList())
    val log: StateFlow<List<String>> = _log.asStateFlow()

    private var torService: TorService? = null
    private var torBound = false
    private var socksPort = 9050
    private var activeSocket: WebSocket? = null

    private fun addLog(line: String) {
        val current = _log.value.toMutableList()
        current.add(line)
        if (current.size > 60) current.removeAt(0)
        _log.value = current
    }

    fun connect(context: Context, rawHost: String, useFakePersona: Boolean = false) {
        if (_status.value.isBusy) return
        activeSocket?.close(1000, null)
        activeSocket = null
        _log.value = emptyList()

        val host = rawHost.trim().lowercase()
        if (!host.endsWith(".onion")) {
            _status.value = ConnStatus.Failed("неверный адрес сервера (нужен адрес .onion)")
            return
        }

        scope.launch {
            _status.value = ConnStatus.StartingTor
            addLog("Запускаю Tor…")

            val torStarted = startAndWaitTor(context.applicationContext)
            if (!torStarted) {
                _status.value = ConnStatus.Failed("Tor не успел запуститься за 8 минут")
                return@launch
            }
            addLog("Tor готов (SOCKS5 :$socksPort)")

            var attempt = 0
            while (isActive) {
                attempt++
                _status.value = ConnStatus.Connecting
                addLog("Попытка $attempt: подключаюсь…")
                try {
                    val registered = attemptOnce(context.applicationContext, host, useFakePersona)
                    addLog("Вход по подписи выполнен")
                    _status.value = ConnStatus.Connected(registered)
                    return@launch
                } catch (e: ServerRejectException) {
                    addLog("Сервер отклонил: ${e.code}")
                    _status.value = ConnStatus.Failed("сервер отклонил запрос (${e.code})")
                    return@launch
                } catch (e: Exception) {
                    addLog("  не вышло: ${e.message ?: "ошибка сети"}")
                    if (attempt >= 6) {
                        _status.value = ConnStatus.Failed("не удалось подключиться (${e.message})")
                        return@launch
                    }
                    delay(3000)
                }
            }
        }
    }

    private suspend fun startAndWaitTor(appContext: Context): Boolean {
        if (!torBound) {
            val intent = Intent(appContext, TorService::class.java)
            appContext.startService(intent)
            appContext.bindService(intent, object : ServiceConnection {
                override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                    val binder = service as? TorService.LocalBinder
                    torService = binder?.service
                    torBound = true
                }
                override fun onServiceDisconnected(name: ComponentName?) {
                    torService = null
                    torBound = false
                }
            }, Context.BIND_AUTO_CREATE)
        }

        val deadline = System.currentTimeMillis() + 480_000L
        var lastState = ""
        while (System.currentTimeMillis() < deadline) {
            val srv = torService
            if (srv != null) {
                val port = srv.socksPort
                if (port > 0) {
                    socksPort = port
                    return true
                }
                val st = srv.status ?: ""
                if (st.isNotEmpty() && st != lastState) {
                    lastState = st
                    addLog("Tor: $st")
                }
            }
            delay(1000)
        }
        return false
    }

    private class ServerRejectException(val code: String) : Exception(code)

    private suspend fun attemptOnce(
        context: Context,
        host: String,
        useFake: Boolean
    ): Boolean = suspendCancellableCoroutine { cont ->
        val proxy = Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", socksPort))
        val client = OkHttpClient.Builder()
            .proxy(proxy)
            .connectTimeout(90, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(90, TimeUnit.SECONDS)
            .build()

        val request = Request.Builder()
            .url("ws://$host:443/ws")
            .build()

        var step = 0

        val ws = client.newWebSocket(request, object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val json = JSONObject(text)
                    val type = json.optString("t")

                    if (step == 0) {
                        if (type != "challenge") {
                            webSocket.close(1002, null)
                            if (cont.isActive) cont.resumeWith(Result.failure(Exception("нет challenge")))
                            return
                        }
                        val nonceB64 = json.optString("nonce")
                        val nonce = Base64.decode(nonceB64, Base64.DEFAULT)
                        addLog("Получен challenge")

                        val payload = nonce + "auth-v1".toByteArray(Charsets.UTF_8)
                        val sig = KeyStore.sign(context, payload, useFake)
                        val idHex = KeyStore.publicKeyHex(context, useFake)

                        val authJson = JSONObject().apply {
                            put("t", "auth")
                            put("rid", "1")
                            put("id", idHex)
                            put("sig", Base64.encodeToString(sig, Base64.NO_WRAP))
                        }
                        step = 1
                        webSocket.send(authJson.toString())
                    } else if (step == 1) {
                        webSocket.close(1000, null)
                        if (type == "error") {
                            val code = json.optString("code", "?")
                            if (cont.isActive) cont.resumeWith(Result.failure(ServerRejectException(code)))
                        } else if (type == "ok") {
                            val registered = json.optBoolean("registered", false)
                            if (cont.isActive) cont.resumeWith(Result.success(registered))
                        } else {
                            if (cont.isActive) cont.resumeWith(Result.failure(Exception("ожидался ok")))
                        }
                    }
                } catch (e: Exception) {
                    webSocket.close(1002, null)
                    if (cont.isActive) cont.resumeWith(Result.failure(e))
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (cont.isActive) cont.resumeWith(Result.failure(t))
            }
        })

        activeSocket = ws
        cont.invokeOnCancellation {
            ws.close(1000, null)
            client.dispatcher.executorService.shutdown()
        }
    }
}
