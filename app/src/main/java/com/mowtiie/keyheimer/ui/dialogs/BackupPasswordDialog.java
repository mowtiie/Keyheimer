package com.mowtiie.keyheimer.ui.dialogs;

import android.app.Dialog;
import android.content.DialogInterface;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.mowtiie.keyheimer.R;
import com.mowtiie.keyheimer.databinding.DialogBackupPasswordBinding;
import com.mowtiie.keyheimer.ui.Views;
import com.mowtiie.keyheimer.util.BackupCrypto;
import com.mowtiie.keyheimer.util.SecurityScreenUtil;

import java.util.Arrays;

/** Asks for the password of a backup being written or read. The parent fragment is the {@link Host}. */
public class BackupPasswordDialog extends DialogFragment {

    public static final String TAG = "backup_password";

    private static final String ARG_URI = "uri";
    private static final String ARG_EXPORT = "export";
    private static final String ARG_WRONG = "wrong";

    public interface Host {
        /** A null password means the user chose to write the file unencrypted. Wipe it after use. */
        void exportBackup(Uri uri, @Nullable char[] password);

        void cancelExport(Uri uri);

        void importEncryptedBackup(Uri uri, char[] password);
    }

    private DialogBackupPasswordBinding binding;

    public static BackupPasswordDialog forExport(Uri uri) {
        return create(uri, true, false);
    }

    public static BackupPasswordDialog forImport(Uri uri, boolean wrongPassword) {
        return create(uri, false, wrongPassword);
    }

    private static BackupPasswordDialog create(Uri uri, boolean export, boolean wrongPassword) {
        Bundle args = new Bundle();
        args.putParcelable(ARG_URI, uri);
        args.putBoolean(ARG_EXPORT, export);
        args.putBoolean(ARG_WRONG, wrongPassword);
        BackupPasswordDialog dialog = new BackupPasswordDialog();
        dialog.setArguments(args);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        boolean export = requireArguments().getBoolean(ARG_EXPORT);
        binding = DialogBackupPasswordBinding.inflate(getLayoutInflater());
        binding.tilBackupPasswordConfirm.setVisibility(export ? View.VISIBLE : View.GONE);
        if (requireArguments().getBoolean(ARG_WRONG)) {
            binding.tilBackupPassword.setError(getString(R.string.field_error_backup_password_wrong));
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(export ? R.string.dialog_title_export : R.string.dialog_title_import_password)
                .setMessage(export ? R.string.dialog_message_export : R.string.dialog_message_import_password)
                .setView(binding.getRoot())
                .setPositiveButton(export ? R.string.dialog_button_export : R.string.dialog_button_import, null)
                .setNegativeButton(R.string.dialog_button_cancel, (dialog, which) -> cancelExport());
        if (export) {
            builder.setNeutralButton(R.string.dialog_button_export_plain, (dialog, which) ->
                    host().exportBackup(uri(), null));
        }
        AlertDialog dialog = builder.create();
        SecurityScreenUtil.apply(dialog.getWindow(), requireContext());
        return dialog;
    }

    @Override
    public void onStart() {
        super.onStart();
        // Set here rather than on the builder, so a password that is too short keeps the dialog open.
        clearErrorOnEdit(binding.inputBackupPassword, binding.tilBackupPassword);
        clearErrorOnEdit(binding.inputBackupPasswordConfirm, binding.tilBackupPasswordConfirm);
        AlertDialog dialog = (AlertDialog) requireDialog();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> submit());
    }

    @Override
    public void onCancel(@NonNull DialogInterface dialog) {
        super.onCancel(dialog);
        cancelExport();
    }

    private void submit() {
        boolean export = requireArguments().getBoolean(ARG_EXPORT);
        char[] password = read(binding.inputBackupPassword);
        if (export) {
            if (password.length < BackupCrypto.MIN_PASSWORD_LENGTH) {
                reject(binding.tilBackupPassword, password, getResources().getQuantityString(
                        R.plurals.field_error_backup_password_length,
                        BackupCrypto.MIN_PASSWORD_LENGTH, BackupCrypto.MIN_PASSWORD_LENGTH));
                return;
            }
            char[] confirmation = read(binding.inputBackupPasswordConfirm);
            boolean matches = Arrays.equals(password, confirmation);
            Arrays.fill(confirmation, '\0');
            if (!matches) {
                reject(binding.tilBackupPasswordConfirm, password,
                        getString(R.string.field_error_backup_password_mismatch));
                return;
            }
            host().exportBackup(uri(), password);
        } else {
            if (password.length == 0) {
                reject(binding.tilBackupPassword, password,
                        getString(R.string.field_error_backup_password_required));
                return;
            }
            host().importEncryptedBackup(uri(), password);
        }
        dismiss();
    }

    private static void clearErrorOnEdit(TextInputEditText input, TextInputLayout layout) {
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                layout.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void reject(TextInputLayout field, char[] password, String message) {
        Arrays.fill(password, '\0');
        binding.tilBackupPassword.setError(null);
        binding.tilBackupPasswordConfirm.setError(null);
        field.setError(message);
    }

    private static char[] read(TextInputEditText input) {
        return Views.charsOf(input.getText());
    }

    private void cancelExport() {
        if (requireArguments().getBoolean(ARG_EXPORT)) {
            host().cancelExport(uri());
        }
    }

    private Uri uri() {
        return requireArguments().getParcelable(ARG_URI);
    }

    private Host host() {
        return (Host) requireParentFragment();
    }
}
