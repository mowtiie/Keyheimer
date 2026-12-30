package com.mowtiie.keyheimer.ui.activities;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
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
import com.mowtiie.keyheimer.R;
import com.mowtiie.keyheimer.data.Secret;
import com.mowtiie.keyheimer.data.SecretDao;
import com.mowtiie.keyheimer.databinding.ActivitySettingsBinding;
import com.mowtiie.keyheimer.data.SecretActions;
import com.mowtiie.keyheimer.ui.Views;
import com.mowtiie.keyheimer.ui.dialogs.BackupPasswordDialog;
import com.mowtiie.keyheimer.util.AppExecutors;
import com.mowtiie.keyheimer.util.AppLockManager;
import com.mowtiie.keyheimer.util.BackupCrypto;
import com.mowtiie.keyheimer.util.BackupManager;
import com.mowtiie.keyheimer.util.BuildInfo;
import com.mowtiie.keyheimer.util.PreferenceKeys;
import com.mowtiie.keyheimer.util.SecurityScreenUtil;
import com.mowtiie.keyheimer.util.ThemeUtil;
import com.mowtiie.keyheimer.util.UnlockPrompt;

import org.json.JSONException;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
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

    public static class SettingsFragment extends PreferenceFragmentCompat
            implements BackupPasswordDialog.Host {

        private static final int TAPS_FOR_EASTER_EGG = 7;

        private SecretDao secretDao;
        private int versionTaps;

        private final ActivityResultLauncher<String> exportLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("application/json"), uri -> {
                    if (uri != null) {
                        showDialog(BackupPasswordDialog.forExport(uri));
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
                    } else if (PreferenceKeys.KEY_APP_LOCK_ENABLED.equals(key)) {
                        updateLockPreferences();
                    }
                };

        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            setPreferencesFromResource(R.xml.preferences_settings, rootKey);
            secretDao = new SecretDao(requireContext());
            setUpDynamicColorPreference();
            setUpAppLockPreference();
            setUpBackupPreferences();
            setUpAboutPreferences();
        }

        @Override
        public void onResume() {
            super.onResume();
            updateLockPreferences();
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

        private SharedPreferences prefs() {
            return PreferenceManager.getDefaultSharedPreferences(requireContext());
        }

        private void setUpAppLockPreference() {
            SwitchPreferenceCompat preference = findPreference(PreferenceKeys.KEY_APP_LOCK_ENABLED);
            if (preference == null) {
                return;
            }
            // Turning the lock on or off takes the screen lock, so whoever has the open app can't change it.
            BiometricPrompt prompt = new BiometricPrompt(this,
                    ContextCompat.getMainExecutor(requireContext()),
                    new BiometricPrompt.AuthenticationCallback() {
                        @Override
                        public void onAuthenticationSucceeded(
                                @NonNull BiometricPrompt.AuthenticationResult result) {
                            AppLockManager.getInstance().setPrompting(false);
                            preference.setChecked(!preference.isChecked());
                        }

                        @Override
                        public void onAuthenticationError(int errorCode, @NonNull CharSequence message) {
                            AppLockManager.getInstance().setPrompting(false);
                        }
                    });
            preference.setOnPreferenceChangeListener((changed, newValue) -> {
                AppLockManager.getInstance().setPrompting(true);
                prompt.authenticate(UnlockPrompt.info(getString(R.string.dialog_title_biometric_prompt)));
                return false;
            });
        }

        private void updateLockPreferences() {
            Preference lock = findPreference(PreferenceKeys.KEY_APP_LOCK_ENABLED);
            Preference timeout = findPreference(PreferenceKeys.KEY_LOCK_TIMEOUT);
            if (lock == null || timeout == null) {
                return;
            }
            boolean secure = AppLockManager.isDeviceSecure(requireContext());
            lock.setEnabled(secure);
            lock.setSummary(secure
                    ? R.string.preference_app_lock_summary
                    : R.string.preference_app_lock_summary_no_screen_lock);
            timeout.setEnabled(AppLockManager.getInstance().isLockConfigured(requireContext()));
        }

        private void setUpBackupPreferences() {
            Preference exportPreference = findPreference(PreferenceKeys.KEY_BACKUP_EXPORT);
            if (exportPreference != null) {
                exportPreference.setOnPreferenceClickListener(clicked -> {
                    exportLauncher.launch(defaultBackupFilename());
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

        private void showDialog(BackupPasswordDialog dialog) {
            if (!getChildFragmentManager().isStateSaved()) {
                dialog.show(getChildFragmentManager(), BackupPasswordDialog.TAG);
            }
        }

        @Override
        public void exportBackup(Uri uri, @Nullable char[] password) {
            Context appContext = requireContext().getApplicationContext();
            AppExecutors.getInstance().diskIO().execute(() -> {
                int message = R.string.toast_export_successful;
                try {
                    List<Secret> secrets = secretDao.getAllWithHistory();
                    if (secrets.isEmpty()) {
                        message = R.string.toast_export_no_secrets;
                        deleteIfEmpty(appContext, uri);
                    } else {
                        // Built fully before the file is opened, so a failure leaves no half a backup.
                        byte[] content = backupOf(secrets, password);
                        try (OutputStream out = appContext.getContentResolver().openOutputStream(uri, "wt")) {
                            if (out == null) {
                                throw new IOException("Unable to open output stream");
                            }
                            out.write(content);
                        }
                    }
                } catch (Exception e) {
                    message = R.string.toast_export_failed;
                } finally {
                    if (password != null) {
                        Arrays.fill(password, '\0');
                    }
                }
                int result = message;
                AppExecutors.getInstance().mainThread(() -> showToast(result));
            });
        }

        private static byte[] backupOf(List<Secret> secrets, @Nullable char[] password)
                throws IOException, JSONException, GeneralSecurityException {
            ByteArrayOutputStream plain = new ByteArrayOutputStream();
            BackupManager.exportToJson(secrets, plain);
            if (password == null) {
                return plain.toByteArray();
            }
            return BackupCrypto.encrypt(plain.toByteArray(), password).getBytes(StandardCharsets.UTF_8);
        }

        @Override
        public void cancelExport(Uri uri) {
            Context appContext = requireContext().getApplicationContext();
            AppExecutors.getInstance().diskIO().execute(() -> deleteIfEmpty(appContext, uri));
        }

        /** The picker already made the file. An existing backup the user picked is left alone. */
        private static void deleteIfEmpty(Context context, Uri uri) {
            try (Cursor cursor = context.getContentResolver().query(
                    uri, new String[]{OpenableColumns.SIZE}, null, null, null)) {
                if (cursor != null && cursor.moveToFirst() && !cursor.isNull(0) && cursor.getLong(0) == 0) {
                    DocumentsContract.deleteDocument(context.getContentResolver(), uri);
                }
            } catch (Exception e) {
                // Leaving an empty file behind is harmless.
            }
        }

        private void performImport(Uri uri) {
            Context appContext = requireContext().getApplicationContext();
            AppExecutors.getInstance().diskIO().execute(() -> {
                try {
                    String text = readBackup(appContext, uri);
                    if (BackupCrypto.isEncrypted(text)) {
                        AppExecutors.getInstance().mainThread(() -> askImportPassword(uri, false));
                    } else {
                        importSecrets(appContext, text);
                    }
                } catch (Exception e) {
                    AppExecutors.getInstance().mainThread(() -> showToast(R.string.toast_import_failed));
                }
            });
        }

        @Override
        public void importEncryptedBackup(Uri uri, char[] password) {
            Context appContext = requireContext().getApplicationContext();
            AppExecutors.getInstance().diskIO().execute(() -> {
                try {
                    byte[] plain = BackupCrypto.decrypt(readBackup(appContext, uri), password);
                    importSecrets(appContext, new String(plain, StandardCharsets.UTF_8));
                } catch (GeneralSecurityException e) {
                    AppExecutors.getInstance().mainThread(() -> askImportPassword(uri, true));
                } catch (Exception e) {
                    AppExecutors.getInstance().mainThread(() -> showToast(R.string.toast_import_failed));
                } finally {
                    Arrays.fill(password, '\0');
                }
            });
        }

        private void askImportPassword(Uri uri, boolean wrongPassword) {
            if (isAdded()) {
                showDialog(BackupPasswordDialog.forImport(uri, wrongPassword));
            }
        }

        private static String readBackup(Context context, Uri uri) throws IOException {
            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                if (in == null) {
                    throw new IOException("Unable to open input stream");
                }
                return BackupManager.readText(in);
            }
        }

        /** Runs on the disk thread. */
        private void importSecrets(Context appContext, String json) throws JSONException {
            List<Secret> parsed = BackupManager.parse(json);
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
