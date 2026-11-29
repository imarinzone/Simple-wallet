package com.example.security

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object BiometricAuthManager {

    /**
     * Checks whether the device has any system biometric (fingerprint/face) or
     * system screen lock credential (PIN, pattern, or password) enrolled.
     */
    fun isBiometricAvailable(context: Context): Boolean {
        val biometricManager = BiometricManager.from(context)
        val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.BIOMETRIC_STRONG
        }
        val canAuth = biometricManager.canAuthenticate(authenticators)
        if (canAuth == BiometricManager.BIOMETRIC_SUCCESS) return true

        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        return keyguardManager?.isDeviceSecure == true
    }

    /**
     * Prompts the Android system biometric dialog (fingerprint/face) with automatic
     * fallback to the system screen lock PIN, pattern, or password.
     */
    fun promptBiometric(
        activity: FragmentActivity,
        title: String = "Unlock One Wallet",
        subtitle: String = "Use your fingerprint or system screen lock to access your cards",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        authenticate(
            activity = activity,
            title = title,
            subtitle = subtitle,
            deviceCredentialOnly = false,
            onSuccess = onSuccess,
            onError = onError
        )
    }

    /**
     * Prompts the Android system PIN, pattern, or password screen lock directly.
     */
    fun promptSystemDeviceCredential(
        activity: FragmentActivity,
        title: String = "Unlock One Wallet",
        subtitle: String = "Enter your phone's system PIN, pattern, or password",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        authenticate(
            activity = activity,
            title = title,
            subtitle = subtitle,
            deviceCredentialOnly = true,
            onSuccess = onSuccess,
            onError = onError
        )
    }

    private fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        deviceCredentialOnly: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isBiometricAvailable(activity)) {
            onError("No system fingerprint or screen lock PIN is set on this device.")
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val biometricPrompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                    ) {
                        onError(errString.toString())
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("Authentication failed. Please try again.")
                }
            }
        )

        val promptInfoBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val allowedAuthenticators = if (deviceCredentialOnly) {
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
            } else {
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            }
            promptInfoBuilder.setAllowedAuthenticators(allowedAuthenticators)
        } else {
            @Suppress("DEPRECATION")
            promptInfoBuilder.setDeviceCredentialAllowed(true)
        }

        try {
            biometricPrompt.authenticate(promptInfoBuilder.build())
        } catch (e: Exception) {
            Log.e("BiometricAuth", "Failed to authenticate: ${e.message}")
            onError(e.message ?: "System authentication failed to start")
        }
    }
}
