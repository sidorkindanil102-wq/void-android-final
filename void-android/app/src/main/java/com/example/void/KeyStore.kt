package com.example.voidapp

import android.content.Context
import android.util.Base64
import com.google.crypto.tink.subtle.Ed25519Sign
import com.google.crypto.tink.subtle.Ed25519Verify

object KeyStore {
    private const val KEY_MAIN_PRIV = "ed25519_main_priv_b64"
    private const val KEY_MAIN_PUB = "ed25519_main_pub_b64"
    private const val KEY_FAKE_PRIV = "ed25519_fake_priv_b64"
    private const val KEY_FAKE_PUB = "ed25519_fake_pub_b64"

    data class KeyPairRaw(val privateKey: ByteArray, val publicKey: ByteArray)

    fun loadOrCreate(context: Context, fake: Boolean = false): KeyPairRaw {
        val store = SecureStore(context)
        val privKeyName = if (fake) KEY_FAKE_PRIV else KEY_MAIN_PRIV
        val pubKeyName = if (fake) KEY_FAKE_PUB else KEY_MAIN_PUB
        val savedPriv = store.getString(privKeyName)
        val savedPub = store.getString(pubKeyName)
        if (savedPriv.isNotEmpty() && savedPub.isNotEmpty()) {
            return KeyPairRaw(Base64.decode(savedPriv, Base64.NO_WRAP), Base64.decode(savedPub, Base64.NO_WRAP))
        }
        val pair = Ed25519Sign.KeyPair.newKeyPair()
        store.putString(privKeyName, Base64.encodeToString(pair.privateKey, Base64.NO_WRAP))
        store.putString(pubKeyName, Base64.encodeToString(pair.publicKey, Base64.NO_WRAP))
        return KeyPairRaw(pair.privateKey, pair.publicKey)
    }

    fun regenerateFake(context: Context): KeyPairRaw {
        val store = SecureStore(context)
        val pair = Ed25519Sign.KeyPair.newKeyPair()
        store.putString(KEY_FAKE_PRIV, Base64.encodeToString(pair.privateKey, Base64.NO_WRAP))
        store.putString(KEY_FAKE_PUB, Base64.encodeToString(pair.publicKey, Base64.NO_WRAP))
        return KeyPairRaw(pair.privateKey, pair.publicKey)
    }

    fun publicKeyHex(context: Context, fake: Boolean = false): String =
        loadOrCreate(context, fake).publicKey.joinToString("") { "%02x".format(it) }

    fun sign(context: Context, data: ByteArray, fake: Boolean = false): ByteArray =
        Ed25519Sign(loadOrCreate(context, fake).privateKey).sign(data)

    fun verify(context: Context, data: ByteArray, signature: ByteArray, fake: Boolean = false): Boolean = try {
        Ed25519Verify(loadOrCreate(context, fake).publicKey).verify(signature, data)
        true
    } catch (_: Exception) { false }
}
