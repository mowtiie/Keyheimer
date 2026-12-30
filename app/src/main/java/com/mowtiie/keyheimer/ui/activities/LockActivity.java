package com.mowtiie.keyheimer.ui.activities;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.mowtiie.keyheimer.R;
import com.mowtiie.keyheimer.databinding.ActivityLockBinding;
import com.mowtiie.keyheimer.util.AppLockManager;
import com.mowtiie.keyheimer.util.UnlockPrompt;

public class LockActivity extends KeyheimerActivity {

    private BiometricPrompt prompt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        ActivityLockBinding binding = ActivityLockBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.lockRoot, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return windowInsets;
        });
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                moveTaskToBack(true);
            }
        });

        // Made on every creation, so a prompt that outlives a rotation still reports back here.
        prompt = new BiometricPrompt(this, ContextCompat.getMainExecutor(this),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        AppLockManager.getInstance().markUnlocked();
                        finish();
                    }
                });
        binding.buttonUnlock.setOnClickListener(v -> showPrompt());

        // Only on first opening: Android 10's PIN screen stops the app, and coming back must not ask twice.
        if (savedInstanceState == null) {
            showPrompt();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        // The phone's screen lock may have been removed meanwhile: there is nothing left to ask for.
        if (!AppLockManager.getInstance().isLockConfigured(this)) {
            AppLockManager.getInstance().markUnlocked();
            finish();
        }
    }

    private void showPrompt() {
        prompt.authenticate(UnlockPrompt.info(getString(R.string.dialog_title_biometric_prompt)));
    }

    @Override
    protected boolean isLockExempt() {
        return true;
    }
}
