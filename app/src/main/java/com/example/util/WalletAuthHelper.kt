package com.example.util

import android.content.Context
import android.content.ContextWrapper
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.fragment.app.FragmentActivity
import java.security.MessageDigest
import java.security.SecureRandom

object WalletAuthHelper {

    fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, saltHex: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "DEER_WALLET_V1:$saltHex:${pin.trim()}".toByteArray(Charsets.UTF_8)
        // Multiple rounds for stronger offline resistance
        var current = digest.digest(input)
        repeat(1000) {
            digest.reset()
            current = digest.digest(current + input)
        }
        return current.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, saltHex: String?, expectedHash: String?): Boolean {
        if (saltHex.isNullOrBlank() || expectedHash.isNullOrBlank()) return false
        return MessageDigest.isEqual(
            hashPin(pin, saltHex).toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun canUseBiometricPrompt(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        return runCatching {
            val bm = context.getSystemService(android.hardware.biometrics.BiometricManager::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                bm?.canAuthenticate(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
                    android.hardware.biometrics.BiometricManager.BIOMETRIC_SUCCESS
            } else {
                true
            }
        }.getOrDefault(false)
    }

    fun showBiometricPrompt(
        context: Context,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onFallbackToPin: (String) -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onFallbackToPin("Biometric prompt requires Android 9+. Use your Wallet PIN.")
            return
        }
        try {
            val signal = CancellationSignal()
            val executor = context.mainExecutor
            val prompt = BiometricPrompt.Builder(context)
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButton("Use Wallet PIN", executor) { _, _ ->
                    onFallbackToPin("Enter your Wallet PIN to authorize.")
                }
                .build()

            prompt.authenticate(
                signal,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        onFallbackToPin(errString?.toString() ?: "Use your Wallet PIN.")
                    }

                    override fun onAuthenticationFailed() {
                        // BiometricPrompt handles retry UI automatically
                    }
                }
            )
        } catch (e: Exception) {
            onFallbackToPin("Biometrics unavailable. Use your Wallet PIN.")
        }
    }

    fun findHostActivity(context: Context?): FragmentActivity? {
        var ctx = context
        while (ctx is ContextWrapper) {
            if (ctx is FragmentActivity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }
}
