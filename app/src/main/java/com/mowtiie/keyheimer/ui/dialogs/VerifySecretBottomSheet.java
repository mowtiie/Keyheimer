package com.mowtiie.keyheimer.ui.dialogs;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.mowtiie.keyheimer.R;
import com.mowtiie.keyheimer.data.Secret;
import com.mowtiie.keyheimer.data.SecretActions;
import com.mowtiie.keyheimer.data.SecretDao;
import com.mowtiie.keyheimer.databinding.BottomSheetVerifySecretBinding;
import com.mowtiie.keyheimer.ui.Views;
import com.mowtiie.keyheimer.ui.activities.AddEditSecretActivity;
import com.mowtiie.keyheimer.util.AppExecutors;
import com.mowtiie.keyheimer.util.HashUtil;
import com.mowtiie.keyheimer.util.SecurityScreenUtil;

import java.util.Arrays;

public class VerifySecretBottomSheet extends BottomSheetDialogFragment {

    public static final String RESULT_CHECKED = "secret_checked";

    private static final String ARG_SECRET_ID = "secret_id";
    private static final String STATE_FAILURES = "state_failures";
    private static final String STATE_PASSED = "state_passed";
    private static final int FAILURES_BEFORE_RESET_OPTION = 3;
    private static final long SUCCESS_AUTO_CLOSE_DELAY_MS = 1500L;

    public static VerifySecretBottomSheet newInstance(String secretId) {
        VerifySecretBottomSheet sheet = new VerifySecretBottomSheet();
        Bundle args = new Bundle();
        args.putString(ARG_SECRET_ID, secretId);
        sheet.setArguments(args);
        return sheet;
    }

    private BottomSheetVerifySecretBinding binding;
    private SecretDao dao;
    private SecretActions actions;
    private boolean passed;
    private Secret secret;
    private int failureCount = 0;
    private final Handler autoCloseHandler = new Handler(Looper.getMainLooper());
    private final Runnable autoCloseRunnable = this::dismissAllowingStateLoss;

    public String getSecretId() {
        return requireArguments().getString(ARG_SECRET_ID);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dao = new SecretDao(requireContext());
        actions = new SecretActions(requireContext());
        if (savedInstanceState != null) {
            failureCount = savedInstanceState.getInt(STATE_FAILURES);
            passed = savedInstanceState.getBoolean(STATE_PASSED);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_FAILURES, failureCount);
        outState.putBoolean(STATE_PASSED, passed);
    }

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() != null && getDialog().getWindow() != null) {
            SecurityScreenUtil.apply(getDialog().getWindow(), requireContext());
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetVerifySecretBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.buttonVerify.setOnClickListener(v -> attemptVerify());
        binding.buttonDone.setOnClickListener(v -> dismiss());
        binding.buttonResetPassphrase.setOnClickListener(v -> openResetPassphrase());

        if (failureCount >= FAILURES_BEFORE_RESET_OPTION) {
            binding.buttonResetPassphrase.setVisibility(View.VISIBLE);
        }
        if (passed) {
            showSuccessState();
        }
        loadSecret(getSecretId());
    }

    private void loadSecret(String secretId) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            Secret loaded = dao.getById(secretId);
            AppExecutors.getInstance().mainThread(() -> bindSecret(loaded));
        });
    }

    private void bindSecret(Secret loaded) {
        if (loaded == null) {
            dismissAllowingStateLoss();
            return;
        }
        secret = loaded;
        binding.textSecretName.setText(secret.getName());
        boolean hasHint = secret.getHint() != null && !secret.getHint().isEmpty();
        binding.tilPassphrase.setHelperText(hasHint ? secret.getHint() : null);
    }

    private void attemptVerify() {
        if (secret == null) {
            return;
        }
        char[] attempt = Views.charsOf(binding.inputPassphrase.getText());
        if (attempt.length == 0) {
            binding.tilPassphrase.setError(getString(R.string.field_error_passphrase_required));
            return;
        }
        binding.tilPassphrase.setError(null);
        binding.buttonVerify.setEnabled(false);

        String secretId = secret.getId();
        byte[] salt = secret.getSalt();
        int iterations = secret.getIterations();
        String storedHash = secret.getHash();

        AppExecutors.getInstance().diskIO().execute(() -> {
            boolean matched = HashUtil.verify(attempt, salt, iterations, storedHash);
            if (matched && iterations < HashUtil.DEFAULT_ITERATIONS) {
                byte[] newSalt = HashUtil.generateSalt();
                String newHash = HashUtil.hash(attempt, newSalt, HashUtil.DEFAULT_ITERATIONS);
                dao.updateCredentials(secretId, newSalt, newHash, HashUtil.DEFAULT_ITERATIONS);
            }
            Arrays.fill(attempt, '\0');
            if (matched) {
                actions.recordPass(secretId);
            } else {
                actions.recordMiss(secretId);
            }
            AppExecutors.getInstance().mainThread(() -> handleResult(matched));
        });
    }

    private void handleResult(boolean matched) {
        if (binding != null) {
            binding.buttonVerify.setEnabled(true);
            triggerHapticFeedback(matched);
        }
        if (matched) {
            onVerifySuccess();
        } else {
            onVerifyFailure();
        }
    }

    private void triggerHapticFeedback(boolean success) {
        int constant = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ? (success ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.REJECT) : HapticFeedbackConstants.KEYBOARD_TAP;
        binding.getRoot().performHapticFeedback(constant);
    }

    private void onVerifySuccess() {
        passed = true;
        notifyChecked();
        showSuccessState();
    }

    private void notifyChecked() {
        if (isAdded()) {
            getParentFragmentManager().setFragmentResult(RESULT_CHECKED, Bundle.EMPTY);
        }
    }

    private void showSuccessState() {
        if (binding == null) {
            return;
        }
        binding.groupInput.setVisibility(View.GONE);
        binding.groupSuccess.setVisibility(View.VISIBLE);
        autoCloseHandler.postDelayed(autoCloseRunnable, SUCCESS_AUTO_CLOSE_DELAY_MS);
    }

    private void onVerifyFailure() {
        failureCount++;
        notifyChecked();

        if (binding == null) {
            return;
        }
        binding.inputPassphrase.setText(null);
        binding.tilPassphrase.setError(getString(R.string.field_error_verify_passphrase));
        binding.inputPassphrase.requestFocus();

        if (failureCount >= FAILURES_BEFORE_RESET_OPTION) {
            binding.buttonResetPassphrase.setVisibility(View.VISIBLE);
        }
    }

    private void openResetPassphrase() {
        Intent intent = new Intent(requireContext(), AddEditSecretActivity.class);
        intent.putExtra(AddEditSecretActivity.EXTRA_SECRET_ID, secret.getId());
        startActivity(intent);
        dismiss();
    }

    @Override
    public void onDestroyView() {
        autoCloseHandler.removeCallbacks(autoCloseRunnable);
        binding = null;
        super.onDestroyView();
    }
}