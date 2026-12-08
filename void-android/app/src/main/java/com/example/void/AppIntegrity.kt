package com.example.voidapp

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

object AppIntegrity {

    private const val EXPECTED_SHA256 = "ЗАМЕНИ_НА_СВОЙ_ОТПЕЧАТОК"

    fun verify(context: Context): Boolean {
        return try {
            val pm = context.packageManager
            val pkg = context.packageName
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
                    .signingInfo?.apkContentsSigners
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
                    .signatures
            } ?: return false

            signatures.any { sig ->
                val md = MessageDigest.getInstance("SHA-256")
                val hash = md.digest(sig.toByteArray())
                hash.joinToString("") { "%02x".format(it) } == EXPECTED_SHA256
            }
        } catch (_: Exception) {
            false
        }
    }
}
