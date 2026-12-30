package com.mowtiie.keyheimer.ui.activities;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;
import androidx.preference.SwitchPreferenceCompat;

import com.google.android.material.color.DynamicColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.mowtiie.keyheimer.R;
import com.mowtiie.keyheimer.data.Secret;
import com.mowtiie.keyheimer.data.SecretDao;
import com.mowtiie.keyheimer.databinding.ActivitySettingsBinding;
import com.mowtiie.keyheimer.data.SecretActions;
import com.mowtiie.keyheimer.ui.Views;
import com.mowtiie.keyheimer.util.AppExecutors;
import com.mowtiie.keyheimer.util.AppLockManager;
import com.mowtiie.keyheimer.util.BackupManager;
import com.mowtiie.keyheimer.util.BuildInfo;
import com.mowtiie.keyheimer.util.PreferenceKeys;
import com.mowtiie.keyheimer.util.SecurityScreenUtil;
import com.mowtiie.keyheimer.util.ThemeUtil;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SettingsActivity extends KeyheimerActivity {

    private ActivitySettingsBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setTitle(R.string.toolbar_settings);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        Views.applySystemBarInsets(binding.settingsRoot, binding.appBarLayout, binding.settingsContainer);

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(binding.settingsContainer.getId(), new SettingsFragment())
                    .commit();
        }
    }

    public static class SettingsFragment extends PreferenceFragmentCompat {

        private static final int TAPS_FOR_EASTER_EGG = 7;

        private SecretDao secretDao;
        private int versionTaps;

        private final ActivityResultLauncher<String> exportLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("application/json"), uri -> {
                    if (uri != null) {
                        performExport(uri);
                    }
                });

        private final ActivityResultLauncher<String[]> importLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(), uri -> {
                    if (uri != null) {
                        performImport(uri);
                    }
                });

        // Held as a field (not a local/lambda-only reference) because
        // SharedPreferences only keeps a weak reference to registered listeners.
        private final SharedPreferences.OnSharedPreferenceChangeListener preferenceChangeListener =
                (sharedPreferences, key) -> {
                    if (PreferenceKeys.KEY_SECURITY_SCREEN.equals(key)) {
                        SecurityScreenUtil.apply(requireActivity().getWindow(), requireContext());
                    } else if (PreferenceKeys.KEY_THEME_MODE.equals(key)) {
                        ThemeUtil.applyNightMode(sharedPreferences);
                    } else if (PreferenceKeys.KEY_THEME_CONTRAST.equals(key)
                            || PreferenceKeys.KEY_DYNAMIC_COLOR.equals(key)) {
                        requireActivity().recreate();
                    } else if (PreferenceKeys.KEY_BIOMETRIC_ENABLED.equals(key)
                            || PreferenceKeys.KEY_APP_LOCK_PASSWORD_HASH.equals(key)) {
                        updateLockTimeoutEnabled();
                    }
                };

        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            setPreferencesFromResource(R.xml.preferences_settings, rootKey);
            secretDao = new SecretDao(requireContext());
            setUpDynamicColorPreference();
            setUpBiometricPreference();
            setUpAppLockPreference();
            setUpBackupPreferences();
            setUpAboutPreferences();
            updateLockTimeoutEnabled();
        }

        @Override
        public void onResume() {
            super.onResume();
            updateLockTimeoutEnabled();
            prefs().registerOnSharedPreferenceChangeListener(preferenceChangeListener);
        }

        @Override
        public void onPause() {
            super.onPause();
            prefs().unregisterOnSharedPreferenceChangeListener(preferenceChangeListener);
        }

        private void setUpDynamicColorPreference() {
            SwitchPreferenceCompat preference = findPreference(PreferenceKeys.KEY_DYNAMIC_COLOR);
            if (preference == null) {
                return;
            }
            if (!DynamicColors.isDynamicColorAvailable()) {
                preference.setEnabled(false);
                preference.setChecked(false);
                preference.setSummary(R.string.preference_switch_dynamic_colors_summary_unsupported);
            }
        }

        private void setUpAboutPreferences() {
            Preference license = findPreference("app_license");
            if (license != null) {
                license.setOnPreferenceClickListener(clicked -> {
                    showLicenseDialog();
                    return true;
                });
            }

            Preference version = findPreference("app_version");
            if (version != null) {
                version.setSummary(BuildInfo.versionName(requireContext()));
                version.setOnPreferenceClickListener(clicked -> {
                    if (++versionTaps == TAPS_FOR_EASTER_EGG) {
                        Toast.makeText(requireContext(), R.string.app_easter_egg, Toast.LENGTH_SHORT).show();
                    }
                    return true;
                });
            }
        }

        private void showLicenseDialog() {
            SecurityScreenUtil.show(requireContext(), new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.preference_app_license)
                    .setIcon(R.drawable.ic_license)
                    .setMessage(readLicenseFromAssets())
                    .setPositiveButton(R.string.dialog_button_close, null));
        }

        private String readLicenseFromAssets() {
            StringBuilder license = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    requireContext().getAssets().open("license.txt"), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    license.append(line).append('\n');
                }
            } catch (IOException e) {
                Toast.makeText(requireContext(), e.getMessage(), Toast.LENGTH_SHORT).show();
            }
            return license.toString();
        }

        /** The stock list preference dialog is an AppCompat one, without Material colors or FLAG_SECURE. */
        @Override
        public void onDisplayPreferenceDialog(@NonNull Preference preference) {
            if (!(preference instanceof ListPreference)) {
                super.onDisplayPreferenceDialog(preference);
                return;
            }
            if (getChildFragmentManager().findFragmentByTag(ChoiceDialog.TAG) == null) {
                ChoiceDialog.newInstance(preference.getKey())
                        .show(getChildFragmentManager(), ChoiceDialog.TAG);
            }
        }

        private void setUpBiometricPreference() {
            SwitchPreferenceCompat preference = findPreference(PreferenceKeys.KEY_BIOMETRIC_ENABLED);
            if (preference == null) {
                return;
            }
            BiometricManager biometricManager = BiometricManager.from(requireContext());
            int canAuthenticate = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
            if (canAuthenticate != BiometricManager.BIOMETRIC_SUCCESS) {
                preference.setEnabled(false);
                preference.setChecked(false);
                preference.setSummary(R.string.preference_switch_biometric_summary_unsupported);
                return;
            }

            preference.setOnPreferenceChangeListener((changedPreference, newValue) -> {
                if (Boolean.TRUE.equals(newValue)) {
                    authenticateBeforeEnablingBiometric((SwitchPreferenceCompat) changedPreference);
                    return false;
                }
                return true;
            });
        }

        private void authenticateBeforeEnablingBiometric(SwitchPreferenceCompat preference) {
            BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                    .setTitle(getString(R.string.dialog_title_biometric_prompt))
                    .setNegativeButtonText(getString(R.string.dialog_button_cancel))
                    .build();

            BiometricPrompt prompt = new BiometricPrompt(this, ContextCompat.getMainExecutor(requireContext()),
                    new BiometricPrompt.AuthenticationCallback() {
                        @Override
                        public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                            preference.setChecked(true);
                        }
                    });
            prompt.authenticate(promptInfo);
        }

        private void setUpAppLockPreference() {
            Preference preference = findPreference(PreferenceKeys.KEY_APP_LOCK);
            if (preference == null) {
                return;
            }
            updateAppLockSummary(preference);
            preference.setOnPreferenceClickListener(clicked -> {
                showAppLockDialog(preference);
                return true;
            });
        }

        private void updateAppLockSummary(Preference preference) {
            boolean hasPassword = !currentPasswordHash().isEmpty();
            preference.setSummary(hasPassword
                    ? R.string.preference_app_lock_summary_set
                    : R.string.preference_app_lock_summary_unset);
        }

        private void showAppLockDialog(Preference preference) {
            View dialogView = LayoutInflater.from(requireContext())
                    .inflate(R.layout.dialog_app_lock_password, null);
            TextInputEditText passwordInput = dialogView.findViewById(R.id.input_app_lock_password);
            TextInputEditText confirmInput = dialogView.findViewById(R.id.input_app_lock_password_confirm);

            MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                    .setIcon(R.drawable.ic_lock)
                    .setTitle(R.string.dialog_title_app_lock)
                    .setMessage(R.string.dialog_message_app_lock)
                    .setView(dialogView)
                    .setPositiveButton(R.string.dialog_button_save, null)
                    .setNegativeButton(R.string.dialog_button_cancel, null);

            if (!currentPasswordHash().isEmpty()) {
                builder.setNeutralButton(R.string.dialog_button_remove, (dialog, which) -> {
                    clearPassword();
                    updateAppLockSummary(preference);
                });
            }

            AlertDialog dialog = SecurityScreenUtil.show(requireContext(), builder);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                char[] password = Views.charsOf(passwordInput.getText());
                char[] confirmPassword = Views.charsOf(confirmInput.getText());
                Context appContext = requireContext().getApplicationContext();

                if (password.length < 6) {
                    passwordInput.setError(getString(R.string.field_error_password_length));
                    Arrays.fill(password, '\0');
                    Arrays.fill(confirmPassword, '\0');
                    return;
                }
                if (!Arrays.equals(password, confirmPassword)) {
                    confirmInput.setError(getString(R.string.field_error_password_mismatch));
                    Arrays.fill(password, '\0');
                    Arrays.fill(confirmPassword, '\0');
                    return;
                }

                Arrays.fill(confirmPassword, '\0');
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
                AppExecutors.getInstance().diskIO().execute(() -> {
                    AppLockManager.getInstance().setPassword(appContext, password);
                    Arrays.fill(password, '\0');
                    AppExecutors.getInstance().mainThread(() -> {
                        dialog.dismiss();
                        if (isAdded()) {
                            updateAppLockSummary(preference);
                        }
                    });
                });
            });
        }

        private void updateLockTimeoutEnabled() {
            Preference preference = findPreference(PreferenceKeys.KEY_LOCK_TIMEOUT);
            if (preference == null) {
                return;
            }
            preference.setEnabled(AppLockManager.getInstance().isLockConfigured(requireContext()));
        }

        private SharedPreferences prefs() {
            return PreferenceManager.getDefaultSharedPreferences(requireContext());
        }

        private String currentPasswordHash() {
            return prefs().getString(PreferenceKeys.KEY_APP_LOCK_PASSWORD_HASH, "");
        }

        private void clearPassword() {
            prefs().edit()
                    .remove(PreferenceKeys.KEY_APP_LOCK_PASSWORD_HASH)
                    .remove(PreferenceKeys.KEY_APP_LOCK_PASSWORD_SALT)
                    .remove(PreferenceKeys.KEY_APP_LOCK_PASSWORD_ITERATIONS)
                    .apply();
        }

        private void setUpBackupPreferences() {
            Preference exportPreference = findPreference(PreferenceKeys.KEY_BACKUP_EXPORT);
            if (exportPreference != null) {
                exportPreference.setOnPreferenceClickListener(clicked -> {
                    SecurityScreenUtil.show(requireContext(), new MaterialAlertDialogBuilder(requireContext())
                            .setTitle(R.string.dialog_title_export)
                            .setMessage(R.string.dialog_message_export)
                            .setPositiveButton(R.string.dialog_button_export,
                                    (dialog, which) -> exportLauncher.launch(defaultBackupFilename()))
                            .setNegativeButton(R.string.dialog_button_cancel, null));
                    return true;
                });
            }

            Preference importPreference = findPreference(PreferenceKeys.KEY_BACKUP_IMPORT);
            if (importPreference != null) {
                importPreference.setOnPreferenceClickListener(clicked -> {
                    importLauncher.launch(new String[]{"application/json"});
                    return true;
                });
            }
        }

        private String defaultBackupFilename() {
            String timestamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
            return "keyheimer-backup-" + timestamp + ".json";
        }

        private void performExport(Uri uri) {
            Context appContext = requireContext().getApplicationContext();
            AppExecutors.getInstance().diskIO().execute(() -> {
                List<Secret> secrets = secretDao.getAll();
                if (secrets.isEmpty()) {
                    AppExecutors.getInstance().mainThread(() -> showToast(R.string.toast_export_no_secrets));
                    return;
                }
                try (OutputStream out = appContext.getContentResolver().openOutputStream(uri, "wt")) {
                    if (out == null) {
                        throw new IOException("Unable to open output stream");
                    }

                    BackupManager.exportToJson(secrets, out);
                    AppExecutors.getInstance().mainThread(() -> showToast(R.string.toast_export_successful));
                } catch (Exception e) {
                    AppExecutors.getInstance().mainThread(() -> showToast(R.string.toast_export_failed));
                }
            });
        }

        private void performImport(Uri uri) {
            Context appContext = requireContext().getApplicationContext();
            AppExecutors.getInstance().diskIO().execute(() -> {
                try (InputStream in = appContext.getContentResolver().openInputStream(uri)) {
                    if (in == null) {
                        throw new IOException("Unable to open input stream");
                    }

                    List<Secret> parsed = BackupManager.importFromJson(in);
                    List<Secret> imported = BackupManager.withoutDuplicates(secretDao.getAll(), parsed);
                    int skipped = parsed.size() - imported.size();
                    new SecretActions(appContext).importAll(imported);
                    // Built from the app context: the screen may be gone by the time the import finishes.
                    String message = skipped == 0
                            ? appContext.getResources().getQuantityString(
                                    R.plurals.toast_import_successful, imported.size(), imported.size())
                            : appContext.getResources().getQuantityString(
                                    R.plurals.toast_import_skipped, skipped, imported.size(), skipped);
                    AppExecutors.getInstance().mainThread(() -> showToast(message));
                } catch (Exception e) {
                    AppExecutors.getInstance().mainThread(() -> showToast(R.string.toast_import_failed));
                }
            });
        }

        private void showToast(int stringRes) {
            if (isAdded()) {
                Toast.makeText(requireContext(), stringRes, Toast.LENGTH_SHORT).show();
            }
        }

        private void showToast(String message) {
            if (isAdded()) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        }
    }

    public static class ChoiceDialog extends DialogFragment {

        private static final String TAG = "choice_dialog";
        private static final String ARG_KEY = "key";

        static ChoiceDialog newInstance(String preferenceKey) {
            Bundle args = new Bundle();
            args.putString(ARG_KEY, preferenceKey);
            ChoiceDialog dialog = new ChoiceDialog();
            dialog.setArguments(args);
            return dialog;
        }

        @NonNull
        @Override
        public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
            PreferenceFragmentCompat screen = (PreferenceFragmentCompat) requireParentFragment();
            ListPreference preference = screen.findPreference(requireArguments().getString(ARG_KEY));
            Dialog dialog = new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(preference.getTitle())
                    .setSingleChoiceItems(preference.getEntries(),
                            preference.findIndexOfValue(preference.getValue()), (choice, which) -> {
                                String value = preference.getEntryValues()[which].toString();
                                if (preference.callChangeListener(value)) {
                                    preference.setValue(value);
                                }
                                choice.dismiss();
                            })
                    .setNegativeButton(R.string.dialog_button_cancel, null)
                    .create();
            SecurityScreenUtil.apply(dialog.getWindow(), requireContext());
            return dialog;
        }
    }
}
