package com.mowtiie.keyheimer.ui.dialogs;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.progressindicator.CircularProgressIndicatorSpec;
import com.google.android.material.progressindicator.IndeterminateDrawable;
import com.mowtiie.keyheimer.R;
import com.mowtiie.keyheimer.data.Check;
import com.mowtiie.keyheimer.data.Secret;
import com.mowtiie.keyheimer.data.SecretActions;
import com.mowtiie.keyheimer.data.SecretDao;
import com.mowtiie.keyheimer.databinding.BottomSheetVerifySecretBinding;
import com.mowtiie.keyheimer.ui.DateText;
import com.mowtiie.keyheimer.ui.Views;
import com.mowtiie.keyheimer.ui.activities.AddEditSecretActivity;
import com.mowtiie.keyheimer.util.AppExecutors;
import com.mowtiie.keyheimer.util.HashUtil;
import com.mowtiie.keyheimer.util.SecurityScreenUtil;

import java.util.Arrays;
import java.util.List;

public class VerifySecretBottomSheet extends BottomSheetDialogFragment {

    public static final String RESULT_CHECKED = "secret_checked";

    private static final String ARG_SECRET_ID = "secret_id";
    private static final String STATE_FAILURES = "state_failures";
    private static final String STATE_PASSED = "state_passed";
    private static final String STATE_HINT_SHOWN = "state_hint_shown";
    private static final String STATE_CHECKING_SINCE = "state_checking_since";
    private static final int FAILURES_BEFORE_RESET_OPTION = 3;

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
    private boolean hintShown;
    // Non-zero while a check is running, so a sheet recreated meanwhile can pick up the result.
    private long checkingSince;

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
            hintShown = savedInstanceState.getBoolean(STATE_HINT_SHOWN);
            checkingSince = savedInstanceState.getLong(STATE_CHECKING_SINCE);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_FAILURES, failureCount);
        outState.putBoolean(STATE_PASSED, passed);
        outState.putBoolean(STATE_HINT_SHOWN, hintShown);
        outState.putLong(STATE_CHECKING_SINCE, checkingSince);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        dialog.getBehavior().setSkipCollapsed(true);
        Window window = dialog.getWindow();
        if (window != null) {
            SecurityScreenUtil.apply(window, requireContext());
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
                    | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        return dialog;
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
        binding.buttonShowHint.setOnClickListener(v -> {
            hintShown = true;
            showHint();
        });
        binding.inputPassphrase.setOnEditorActionListener((input, actionId, event) -> {
            boolean enterKey = event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN;
            if (actionId == EditorInfo.IME_ACTION_DONE || enterKey) {
                attemptVerify();
                return true;
            }
            return false;
        });

        if (failureCount >= FAILURES_BEFORE_RESET_OPTION) {
            binding.buttonResetPassphrase.setVisibility(View.VISIBLE);
        }
        if (passed) {
            showSuccessState();
        } else {
            binding.inputPassphrase.requestFocus();
        }
        loadSecret(getSecretId());
    }

    private void loadSecret(String secretId) {
        long pendingSince = checkingSince;
        AppExecutors.getInstance().diskIO().execute(() -> {
            Secret loaded = dao.getById(secretId);
            // A check started before rotation ran ahead of this, on the same thread.
            Check outcome = pendingSince > 0 ? lastCheckSince(secretId, pendingSince) : null;
            AppExecutors.getInstance().mainThread(() -> bindSecret(loaded, outcome));
        });
    }

    @Nullable
    private Check lastCheckSince(String secretId, long since) {
        List<Check> history = dao.getHistory(secretId);
        Check last = history.isEmpty() ? null : history.get(history.size() - 1);
        return last != null && last.getCheckedAt() >= since ? last : null;
    }

    private void bindSecret(Secret loaded, @Nullable Check pendingOutcome) {
        if (loaded == null) {
            dismissAllowingStateLoss();
            return;
        }
        secret = loaded;
        binding.textSecretName.setText(secret.getName());
        boolean hasHint = secret.getHint() != null && !secret.getHint().isEmpty();
        binding.buttonShowHint.setVisibility(hasHint && !hintShown ? View.VISIBLE : View.GONE);
        if (hintShown) {
            showHint();
        }
        if (pendingOutcome != null && !passed) {
            checkingSince = 0;
            if (pendingOutcome.isPassed()) {
                onVerifySuccess();
            } else {
                onVerifyFailure();
            }
        } else if (passed) {
            showNextCheck();
        }
    }

    private void showHint() {
        if (binding == null || secret == null || secret.getHint() == null) {
            return;
        }
        binding.textHint.setText(secret.getHint());
        binding.textHint.setVisibility(View.VISIBLE);
        binding.buttonShowHint.setVisibility(View.GONE);
    }

    private void showNextCheck() {
        if (binding != null && secret != null) {
            binding.textNextCheck.setText(secret.isActive()
                    ? DateText.nextCheck(requireContext(), secret.getNextTriggerAt())
                    : getString(R.string.reminders_paused));
        }
    }

    private void setChecking(boolean checking) {
        if (binding == null) {
            return;
        }
        binding.buttonVerify.setEnabled(!checking);
        binding.buttonVerify.setText(checking ? R.string.button_checking : R.string.dialog_button_verify);
        Drawable spinner = null;
        if (checking) {
            CircularProgressIndicatorSpec spec = new CircularProgressIndicatorSpec(
                    requireContext(), null, 0,
                    com.google.android.material.R.style.Widget_Material3_CircularProgressIndicator_ExtraSmall);
            spinner = IndeterminateDrawable.createCircularDrawable(requireContext(), spec);
        }
        binding.buttonVerify.setIcon(spinner);
    }

    private void attemptVerify() {
        if (secret == null) {
            return;
        }
        if (!binding.buttonVerify.isEnabled()) {
            return;
        }
        char[] attempt = Views.charsOf(binding.inputPassphrase.getText());
        if (attempt.length == 0) {
            binding.tilPassphrase.setError(getString(R.string.field_error_passphrase_required));
            return;
        }
        binding.tilPassphrase.setError(null);
        checkingSince = System.currentTimeMillis();
        setChecking(true);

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
            Secret updated = dao.getById(secretId);
            AppExecutors.getInstance().mainThread(() -> {
                if (updated != null) {
                    secret = updated;
                }
                handleResult(matched);
            });
        });
    }

    private void handleResult(boolean matched) {
        checkingSince = 0;
        if (binding != null) {
            setChecking(false);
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
        WindowInsetsControllerCompat insets = keyboard();
        if (insets != null) {
            insets.hide(WindowInsetsCompat.Type.ime());
        }
        showNextCheck();
    }

    @Nullable
    private WindowInsetsControllerCompat keyboard() {
        Dialog dialog = getDialog();
        return dialog == null || dialog.getWindow() == null ? null
                : WindowCompat.getInsetsController(dialog.getWindow(), binding.getRoot());
    }

    private void onVerifyFailure() {
        failureCount++;
        notifyChecked();

        if (binding == null) {
            return;
        }
        binding.inputPassphrase.setText(null);
        binding.tilPassphrase.setError(getString(failureCount >= FAILURES_BEFORE_RESET_OPTION
                ? R.string.field_error_verify_passphrase_reset
                : R.string.field_error_verify_passphrase));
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
        binding = null;
        super.onDestroyView();
    }
}