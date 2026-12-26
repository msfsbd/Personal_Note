package com.green.personalnote;

import android.content.Context;

import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class BiometricHelper {
    private final Context context;
    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;

    public interface BiometricCallback {
        void onSuccess();

        void onError(String error);

        void onFailed();
    }

    public BiometricHelper(Context context) {
        this.context = context;
    }

    public boolean canAuthenticate() {
        BiometricManager biometricManager = BiometricManager.from(context);
        int result = biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.DEVICE_CREDENTIAL);
        return result == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public void showBiometricPrompt(String title, String subtitle, BiometricCallback callback) {
        if (!(context instanceof FragmentActivity)) {
            callback.onError("Context must be a FragmentActivity");
            return;
        }

        FragmentActivity activity = (FragmentActivity) context;
        biometricPrompt = new BiometricPrompt(activity, ContextCompat.getMainExecutor(context),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationError(int errorCode, CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        callback.onError(errString.toString());
                    }

                    @Override
                    public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        callback.onSuccess();
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        callback.onFailed();
                    }
                });

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG
                        | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                .build(); // নেগেটিভ বাটন বাদ দেওয়া হয়েছে

        biometricPrompt.authenticate(promptInfo);
    }

    public void showBiometricNotAvailableDialog() {
        new MaterialAlertDialogBuilder(context)
                .setTitle("Biometric Unavailable")
                .setMessage(
                        "Biometric authentication is not available. Please set up fingerprint or device credentials in your device settings.")
                .setPositiveButton("OK", null)
                .show();
    }
}
