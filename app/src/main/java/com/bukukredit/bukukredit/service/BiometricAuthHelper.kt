package com.bukukredit.bukukredit.service

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

enum class BiometricAvailability {
    AVAILABLE,
    NONE_ENROLLED,
    NO_HARDWARE,
    UNAVAILABLE
}

/**
 * Native AndroidX BiometricPrompt helper supporting Fingerprint & Face authentication
 * with graceful hardware capability checks and safe fallback to 6-digit PIN / device credential.
 */
object BiometricAuthHelper {
    private const val ALLOWED_AUTHENTICATORS =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK

    fun checkAvailability(context: Context): BiometricAvailability {
        val manager = BiometricManager.from(context.applicationContext)
        return when (manager.canAuthenticate(ALLOWED_AUTHENTICATORS)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NONE_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE,
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricAvailability.NO_HARDWARE
            else -> BiometricAvailability.UNAVAILABLE
        }
    }

    fun availabilityLabel(status: BiometricAvailability): String = when (status) {
        BiometricAvailability.AVAILABLE -> "Sidik Jari / Wajah siap digunakan"
        BiometricAvailability.NONE_ENROLLED -> "Belum ada sidik jari / wajah terdaftar di pengaturan HP"
        BiometricAvailability.NO_HARDWARE -> "Perangkat tidak memiliki sensor biometrik"
        BiometricAvailability.UNAVAILABLE -> "Sensor biometrik sementara tidak tersedia"
    }

    tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
        is FragmentActivity -> this
        is ContextWrapper -> baseContext.findFragmentActivity()
        else -> null
    }

    fun authenticate(
        context: Context,
        title: String = "Verifikasi Biometrik",
        subtitle: String = "Gunakan sidik jari atau pemindaian wajah untuk melanjutkan",
        negativeButtonText: String = "Gunakan PIN / Batal",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val activity = context.findFragmentActivity()
        if (activity == null) {
            onError("Konteks layar tidak mendukung dialog biometrik.")
            return
        }
        val availability = checkAvailability(activity)
        if (availability != BiometricAvailability.AVAILABLE) {
            onError(availabilityLabel(availability))
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                    errorCode != BiometricPrompt.ERROR_USER_CANCELED
                ) {
                    onError(errString.toString())
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                // Android system prompt stays open for retry
            }
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButtonText)
            .setAllowedAuthenticators(ALLOWED_AUTHENTICATORS)
            .build()

        runCatching {
            BiometricPrompt(activity, executor, callback).authenticate(promptInfo)
        }.onFailure { err ->
            onError(err.localizedMessage ?: "Gagal membuka sensor biometrik.")
        }
    }
}
