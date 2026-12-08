package com.example.voidapp

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.PublicKey
import java.security.Signature

object KeyStore {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val ALIAS_MAIN = "void_ed25519_main"
    private const val ALIAS_FAKE = "void_ed25519_fake"

    fun loadOrCreate(fake: Boolean = false): PublicKey {
        val alias = if (fake) ALIAS_FAKE else ALIAS_MAIN
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (!ks.containsAlias(alias)) {
            generateKey(alias)
        }
        return ks.getCertificate(alias).publicKey
    }

    private fun generateKey(alias: String) {
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
        )
            .setAlgorithmParameterSpec(java.security.spec.ECGenParameterSpec("Ed25519"))
            .setDigests(KeyProperties.DIGEST_NONE)
            .setUserAuthenticationRequired(false)
            .setIsStrongBoxBacked(true)
            .build()

        val kpg = KeyPairGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_EC,
            ANDROID_KEYSTORE
        )
        kpg.initialize(spec)
        kpg.generateKeyPair()
    }

    fun publicKeyHex(fake: Boolean = false): String {
        val pub = loadOrCreate(fake)
        return pub.encoded.joinToString("") { "%02x".format(it) }
    }

    fun sign(data: ByteArray, fake: Boolean = false): ByteArray {
        val alias = if (fake) ALIAS_FAKE else ALIAS_MAIN
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val priv = ks.getKey(alias, null) as PrivateKey
        val sig = Signature.getInstance("Ed25519")
        sig.initSign(priv)
        sig.update(data)
        return sig.sign()
    }

    fun verify(data: ByteArray, signature: ByteArray, fake: Boolean = false): Boolean {
        val pub = loadOrCreate(fake)
        val sig = Signature.getInstance("Ed25519")
        sig.initVerify(pub)
        sig.update(data)
        return sig.verify(signature)
    }
}
