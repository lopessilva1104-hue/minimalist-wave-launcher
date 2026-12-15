package com.minimalist.wavelauncher.ui.util

import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object BiometricAuthHelper {

    fun authenticateForHiddenApps(
        activity: FragmentActivity,
        title: String = "Proteção de Apps Ocultos",
        subtitle: String = "Confirme sua identidade com biometria ou PIN do aparelho",
        onAuthenticated: () -> Unit,
        onErrorOrCancelled: (String?) -> Unit = {}
    ) {
        val biometricManager = BiometricManager.from(activity)
        val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Authenticators.BIOMETRIC_STRONG or Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL
        } else {
            Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL
        }

        val canAuth = biometricManager.canAuthenticate(authenticators)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            // If device has no lockscreen PIN/biometric enrolled at all, allow access gracefully
            if (canAuth == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ||
                canAuth == BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE
            ) {
                onAuthenticated()
            } else {
                onErrorOrCancelled("Autenticação indisponível neste dispositivo")
            }
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onAuthenticated()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_CANCELED
                    ) {
                        onErrorOrCancelled(errString.toString())
                    } else {
                        onErrorOrCancelled(null)
                    }
                }
            }
        )

        val promptInfoBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            promptInfoBuilder.setAllowedAuthenticators(authenticators)
        } else {
            @Suppress("DEPRECATION")
            promptInfoBuilder.setDeviceCredentialAllowed(true)
        }

        runCatching {
            prompt.authenticate(promptInfoBuilder.build())
        }.onFailure {
            onErrorOrCancelled(it.localizedMessage)
        }
    }
}
