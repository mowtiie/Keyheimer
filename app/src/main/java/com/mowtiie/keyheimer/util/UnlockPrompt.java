package com.mowtiie.keyheimer.util;

import static androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK;
import static androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL;

import androidx.biometric.BiometricPrompt;

public final class UnlockPrompt {

    private UnlockPrompt() {
    }

    /** Fingerprint, face, or the phone's PIN. This pair also works on Android 10. */
    public static BiometricPrompt.PromptInfo info(CharSequence title) {
        return new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setAllowedAuthenticators(BIOMETRIC_WEAK | DEVICE_CREDENTIAL)
                .build();
    }
}
