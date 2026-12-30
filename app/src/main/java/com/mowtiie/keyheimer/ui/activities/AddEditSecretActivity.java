package com.mowtiie.keyheimer.ui.activities;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.mowtiie.keyheimer.R;
import com.mowtiie.keyheimer.data.Secret;
import com.mowtiie.keyheimer.data.SecretDao;
import com.mowtiie.keyheimer.databinding.ActivityAddEditSecretBinding;
import com.mowtiie.keyheimer.data.SecretActions;
import com.mowtiie.keyheimer.ui.DateText;
import com.mowtiie.keyheimer.ui.Views;
import com.mowtiie.keyheimer.util.AppExecutors;
import com.mowtiie.keyheimer.util.Growth;
import com.mowtiie.keyheimer.util.HashUtil;
import com.mowtiie.keyheimer.util.HintCheck;
import com.mowtiie.keyheimer.util.IntervalConverter;
import com.mowtiie.keyheimer.util.SecurityScreenUtil;

import java.util.Arrays;
import java.util.Calendar;
import java.util.UUID;

public class AddEditSecretActivity extends KeyheimerActivity {

    public static final String EXTRA_SECRET_ID = "secret_id";

    private static final Secret.IntervalUnit[] INTERVAL_UNITS = {
            Secret.IntervalUnit.DAY, Secret.IntervalUnit.WEEK, Secret.IntervalUnit.MONTH
    };
    private static final String STATE_HOUR = "state_hour";
    private static final String STATE_MINUTE = "state_minute";
    private static final String STATE_UNIT = "state_unit";
    private static final String STATE_PENDING_ID = "state_pending_id";
    private static final String STATE_PENDING_SINCE = "state_pending_since";
    private static final String TIME_PICKER_TAG = "reminder_time_picker";
    private static final int DEFAULT_REMINDER_HOUR = 9;
    private static final int DEFAULT_REMINDER_MINUTE = 0;

    // The id of a save refused for its hint, for a screen recreated while it ran. Disk thread only.
    private static String hintRefusedId;

    private ActivityAddEditSecretBinding binding;
    private SecretDao dao;
    private boolean editMode;
    private boolean restoredState;
    private Secret existingSecret;
    private int selectedUnit;
    private int selectedHour = DEFAULT_REMINDER_HOUR;
    private int selectedMinute = DEFAULT_REMINDER_MINUTE;
    // Set while a save is running; kept across rotation so the same secret is never saved twice.
    private String pendingId;
    private long pendingSince;

    private final OnBackPressedCallback discardGuard = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            confirmDiscard();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityAddEditSecretBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        restoredState = savedInstanceState != null;
        if (restoredState) {
            selectedUnit = savedInstanceState.getInt(STATE_UNIT);
            selectedHour = savedInstanceState.getInt(STATE_HOUR, selectedHour);
            selectedMinute = savedInstanceState.getInt(STATE_MINUTE, selectedMinute);
            pendingId = savedInstanceState.getString(STATE_PENDING_ID);
            pendingSince = savedInstanceState.getLong(STATE_PENDING_SINCE);
        }

        String secretId = getIntent().getStringExtra(EXTRA_SECRET_ID);
        editMode = secretId != null;

        dao = new SecretDao(this);

        binding.toolbar.setTitle(editMode ? R.string.toolbar_edit : R.string.toolbar_create);
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        getOnBackPressedDispatcher().addCallback(this, discardGuard);
        Views.applySystemBarInsets(binding.addEditRoot, binding.appBarLayout, binding.scrollContent);

        binding.inputReminderTime.setOnClickListener(v -> openTimePicker());
        binding.inputIntervalUnit.setOnItemClickListener((parent, view, position, id) -> {
            selectedUnit = position;
            onFormChanged();
        });
        binding.buttonHistory.setVisibility(editMode ? View.VISIBLE : View.GONE);
        binding.buttonHistory.setOnClickListener(v -> startActivity(
                new Intent(this, HistoryActivity.class)
                        .putExtra(HistoryActivity.EXTRA_SECRET_ID, secretId)));
        binding.switchActive.setOnCheckedChangeListener((button, checked) -> onFormChanged());
        binding.switchGrow.setOnCheckedChangeListener((button, checked) -> onFormChanged());

        // A picker open during rotation is restored without its listener.
        Fragment openPicker = getSupportFragmentManager().findFragmentByTag(TIME_PICKER_TAG);
        if (openPicker != null) {
            listenForTime((MaterialTimePicker) openPicker);
        }
        if (editMode) {
            binding.tilPassphrase.setHelperText(getString(R.string.field_passphrase_helper_edit));
            loadExistingSecret(secretId);
        } else {
            showUnit();
            updateTimeDisplay();
            if (!restoredState) {
                getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
                binding.inputName.requestFocus();
            }
        }
        if (pendingId != null) {
            awaitPendingSave();
        }
    }

    @Override
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        // Attached once the fields have their restored text, so restoring doesn't count as typing.
        clearErrorOnEdit(binding.inputName, binding.tilName);
        clearErrorOnEdit(binding.inputHint, binding.tilHint);
        clearErrorOnEdit(binding.inputPassphrase, binding.tilPassphrase);
        clearErrorOnEdit(binding.inputConfirmPassphrase, binding.tilConfirmPassphrase);
        clearErrorOnEdit(binding.inputIntervalValue, binding.tilIntervalValue);
        onFormChanged();
    }

    private void clearErrorOnEdit(TextInputEditText input, TextInputLayout layout) {
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                layout.setError(null);
                onFormChanged();
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_UNIT, selectedUnit);
        outState.putInt(STATE_HOUR, selectedHour);
        outState.putInt(STATE_MINUTE, selectedMinute);
        outState.putString(STATE_PENDING_ID, pendingId);
        outState.putLong(STATE_PENDING_SINCE, pendingSince);
    }

    private void showUnit() {
        binding.inputIntervalUnit.setText(
                getResources().getStringArray(R.array.interval_units)[selectedUnit], false);
    }

    private void openTimePicker() {
        int clockFormat = DateFormat.is24HourFormat(this) ? TimeFormat.CLOCK_24H : TimeFormat.CLOCK_12H;
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(clockFormat)
                .setHour(selectedHour)
                .setMinute(selectedMinute)
                .setTitleText(R.string.dialog_title_reminder_time)
                .build();
        listenForTime(picker);
        picker.show(getSupportFragmentManager(), TIME_PICKER_TAG);
    }

    private void listenForTime(MaterialTimePicker picker) {
        picker.addOnPositiveButtonClickListener(v -> {
            selectedHour = picker.getHour();
            selectedMinute = picker.getMinute();
            updateTimeDisplay();
            onFormChanged();
        });
    }

    private void updateTimeDisplay() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, selectedHour);
        calendar.set(Calendar.MINUTE, selectedMinute);
        binding.inputReminderTime.setText(DateFormat.getTimeFormat(this).format(calendar.getTime()));
    }

    private void onFormChanged() {
        updateNextCheck();
        discardGuard.setEnabled(hasUnsavedChanges());
    }

    private void updateNextCheck() {
        int value = parsePositiveInt(textOf(binding.inputIntervalValue));
        Secret.IntervalUnit unit = INTERVAL_UNITS[selectedUnit];
        String preview = null;
        if (!binding.switchActive.isChecked()) {
            preview = getString(R.string.reminders_paused);
        } else if (IntervalConverter.isValidInterval(value, unit)) {
            boolean grows = binding.switchGrow.isChecked();
            long next = needsNewTime(value, unit, true, grows)
                    ? IntervalConverter.computeNextTriggerAt(
                            Growth.effectiveInterval(value, unit, multiplierFor(value, unit, true, grows)),
                            unit, selectedHour, selectedMinute)
                    : existingSecret.getNextTriggerAt();
            preview = DateText.nextCheck(this, next);
        }
        binding.textNextCheck.setText(preview);
        binding.textNextCheck.setVisibility(preview == null ? View.GONE : View.VISIBLE);
    }

    private boolean scheduleChanged(int intervalValue, Secret.IntervalUnit unit, boolean active) {
        return existingSecret == null
                || existingSecret.getIntervalValue() != intervalValue
                || existingSecret.getIntervalUnit() != unit
                || existingSecret.getReminderHour() != selectedHour
                || existingSecret.getReminderMinute() != selectedMinute
                || (!existingSecret.isActive() && active);
    }

    /** A changed schedule starts growth over; so does turning growth off. */
    private int multiplierFor(int intervalValue, Secret.IntervalUnit unit, boolean active, boolean grows) {
        return !grows || scheduleChanged(intervalValue, unit, active) ? 1 : existingSecret.getMultiplier();
    }

    private boolean needsNewTime(int intervalValue, Secret.IntervalUnit unit, boolean active, boolean grows) {
        return scheduleChanged(intervalValue, unit, active)
                || Growth.effectiveInterval(intervalValue, unit, multiplierFor(intervalValue, unit, active, grows))
                != existingSecret.getEffectiveInterval();
    }

    private boolean hasUnsavedChanges() {
        boolean typedPassphrase = binding.inputPassphrase.length() > 0
                || binding.inputConfirmPassphrase.length() > 0;
        if (!editMode) {
            return typedPassphrase || binding.switchGrow.isChecked() || binding.inputName.length() > 0 || binding.inputHint.length() > 0
                    || binding.inputIntervalValue.length() > 0;
        }
        if (existingSecret == null) {
            return false;
        }
        String hint = existingSecret.getHint() == null ? "" : existingSecret.getHint();
        return typedPassphrase
                || !textOf(binding.inputName).equals(existingSecret.getName())
                || !textOf(binding.inputHint).equals(hint)
                || !textOf(binding.inputIntervalValue).equals(String.valueOf(existingSecret.getIntervalValue()))
                || INTERVAL_UNITS[selectedUnit] != existingSecret.getIntervalUnit()
                || selectedHour != existingSecret.getReminderHour()
                || selectedMinute != existingSecret.getReminderMinute()
                || binding.switchActive.isChecked() != existingSecret.isActive()
                || binding.switchGrow.isChecked() != existingSecret.isGrowInterval();
    }

    private void confirmDiscard() {
        SecurityScreenUtil.show(this, new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_title_discard)
                .setPositiveButton(R.string.dialog_button_discard, (dialog, which) -> finish())
                .setNegativeButton(R.string.dialog_button_keep_editing, null));
    }

    private void loadExistingSecret(String secretId) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            Secret secret = dao.getById(secretId);
            AppExecutors.getInstance().mainThread(() -> populateFields(secret));
        });
    }

    private void populateFields(Secret secret) {
        if (secret == null) {
            finish();
            return;
        }
        existingSecret = secret;
        if (!restoredState) {
            binding.inputName.setText(secret.getName());
            binding.inputHint.setText(secret.getHint());
            binding.inputIntervalValue.setText(String.valueOf(secret.getIntervalValue()));
            selectedUnit = indexOfUnit(secret.getIntervalUnit());
            selectedHour = secret.getReminderHour();
            selectedMinute = secret.getReminderMinute();
            updateTimeDisplay();
            binding.switchActive.setChecked(secret.isActive());
            binding.switchGrow.setChecked(secret.isGrowInterval());
        } else {
            updateTimeDisplay();
        }
        showUnit();
        bindStats(secret);
        invalidateOptionsMenu();
        onFormChanged();
    }

    private void bindStats(Secret secret) {
        int totalAttempts = secret.getSuccessCount() + secret.getFailCount();
        if (totalAttempts == 0) {
            binding.textSecretStats.setVisibility(View.GONE);
            return;
        }
        binding.textSecretStats.setVisibility(View.VISIBLE);
        binding.textSecretStats.setText(getResources().getQuantityString(
                R.plurals.field_secret_stats, totalAttempts, secret.getSuccessCount(), totalAttempts));
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_add_edit_secret, menu);
        menu.findItem(R.id.action_delete).setVisible(editMode);
        menu.findItem(R.id.action_save).setEnabled(pendingId == null);
        menu.findItem(R.id.action_delete).setEnabled(pendingId == null);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            getOnBackPressedDispatcher().onBackPressed();
            return true;
        }
        if (item.getItemId() == R.id.action_save) {
            attemptSave();
            return true;
        }
        if (item.getItemId() == R.id.action_delete) {
            if (existingSecret != null) {
                confirmDelete();
            }
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showError(TextInputLayout layout, String message) {
        layout.setError(message);
        layout.requestFocus();
    }

    private void attemptSave() {
        if (pendingId != null || (editMode && existingSecret == null)) {
            return;
        }
        String name = textOf(binding.inputName);
        if (name.isEmpty()) {
            showError(binding.tilName, getString(R.string.field_error_name_required));
            return;
        }

        int intervalValue = parsePositiveInt(textOf(binding.inputIntervalValue));
        Secret.IntervalUnit intervalUnit = INTERVAL_UNITS[selectedUnit];
        String hint = textOf(binding.inputHint);

        char[] passphrase = Views.charsOf(binding.inputPassphrase.getText());
        char[] confirmPassphrase = Views.charsOf(binding.inputConfirmPassphrase.getText());
        boolean changingPassphrase = passphrase.length > 0;

        TextInputLayout invalid = null;
        String message = null;
        if (!editMode && !changingPassphrase) {
            invalid = binding.tilPassphrase;
            message = getString(R.string.field_error_passphrase_required);
        } else if (changingPassphrase && !Arrays.equals(passphrase, confirmPassphrase)) {
            invalid = binding.tilConfirmPassphrase;
            message = getString(R.string.field_error_passphrase_mismatch);
        } else if (HintCheck.revealsPassphrase(hint, passphrase)) {
            invalid = binding.tilHint;
            message = getString(R.string.field_error_hint_reveals);
        } else if (intervalValue <= 0) {
            invalid = binding.tilIntervalValue;
            message = getString(R.string.field_error_interval_value_required);
        } else if (!IntervalConverter.isValidInterval(intervalValue, intervalUnit)) {
            invalid = binding.tilIntervalValue;
            message = getString(R.string.field_error_interval_value_range,
                    IntervalConverter.maxIntervalValue(intervalUnit));
        }
        Arrays.fill(confirmPassphrase, '\0');
        if (invalid != null) {
            Arrays.fill(passphrase, '\0');
            showError(invalid, message);
            return;
        }

        boolean active = binding.switchActive.isChecked();
        boolean grows = binding.switchGrow.isChecked();
        boolean rescheduled = needsNewTime(intervalValue, intervalUnit, active, grows);
        int multiplier = multiplierFor(intervalValue, intervalUnit, active, grows);
        Secret secret = existingSecret != null ? existingSecret.copy() : new Secret();
        if (existingSecret == null) {
            secret.setId(UUID.randomUUID().toString());
        }
        secret.setName(name);
        secret.setHint(hint.isEmpty() ? null : hint);
        secret.setIntervalValue(intervalValue);
        secret.setIntervalUnit(intervalUnit);
        secret.setActive(active);
        secret.setGrowInterval(grows);
        secret.setMultiplier(multiplier);
        secret.setReminderHour(selectedHour);
        secret.setReminderMinute(selectedMinute);
        if (rescheduled) {
            secret.setNextTriggerAt(IntervalConverter.computeNextTriggerAt(
                    secret.getEffectiveInterval(), intervalUnit, selectedHour, selectedMinute));
            secret.setDueAt(null);
        }

        pendingId = secret.getId();
        pendingSince = System.currentTimeMillis();
        showSaving(true);
        persistAndSchedule(secret, changingPassphrase ? passphrase : null, rescheduled);
    }

    private void showSaving(boolean saving) {
        binding.progressSaving.setVisibility(saving ? View.VISIBLE : View.INVISIBLE);
        invalidateOptionsMenu();
    }

    private void persistAndSchedule(Secret secret, char[] passphrase, boolean rescheduled) {
        Context appContext = getApplicationContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            if (passphrase != null) {
                byte[] salt = HashUtil.generateSalt();
                int iterations = HashUtil.DEFAULT_ITERATIONS;
                secret.setSalt(salt);
                secret.setIterations(iterations);
                secret.setHash(HashUtil.hash(passphrase, salt, iterations));
                Arrays.fill(passphrase, '\0');
            } else if (secret.getHint() != null && HashUtil.verify(secret.getHint().toCharArray(),
                    secret.getSalt(), secret.getIterations(), secret.getHash())) {
                // With the passphrase left unchanged, only a hint that is exactly it can be caught.
                hintRefusedId = secret.getId();
                AppExecutors.getInstance().mainThread(this::onHintRefused);
                return;
            }
            if (editMode) {
                keepCurrentProgress(secret, dao.getById(secret.getId()), rescheduled);
            }
            hintRefusedId = null;
            boolean saved = new SecretActions(appContext).save(secret, !editMode);
            AppExecutors.getInstance().mainThread(() -> onSaveFinished(saved));
        });
    }

    /** A reminder or check may have happened since the form was loaded. */
    private static void keepCurrentProgress(Secret edited, Secret current, boolean rescheduled) {
        if (current == null) {
            return;
        }
        edited.setLastVerifiedAt(current.getLastVerifiedAt());
        edited.setSuccessCount(current.getSuccessCount());
        edited.setFailCount(current.getFailCount());
        if (!rescheduled) {
            edited.setNextTriggerAt(current.getNextTriggerAt());
            edited.setMultiplier(current.getMultiplier());
            edited.setDueAt(current.getDueAt());
        }
    }

    /** A save started before rotation is still queued ahead of this on the single disk thread. */
    private void awaitPendingSave() {
        showSaving(true);
        String id = pendingId;
        long since = pendingSince;
        AppExecutors.getInstance().diskIO().execute(() -> {
            Secret stored = dao.getById(id);
            boolean saved = stored != null && stored.getUpdatedAt() >= since;
            boolean hintRefused = id.equals(hintRefusedId);
            AppExecutors.getInstance().mainThread(() -> {
                if (hintRefused) {
                    onHintRefused();
                } else {
                    onSaveFinished(saved);
                }
            });
        });
    }

    private void onHintRefused() {
        if (isDestroyed() || isFinishing()) {
            return;
        }
        pendingId = null;
        showSaving(false);
        showError(binding.tilHint, getString(R.string.field_error_hint_reveals));
    }

    private void onSaveFinished(boolean saved) {
        if (isDestroyed() || isFinishing()) {
            return;
        }
        if (saved) {
            finish();
            return;
        }
        pendingId = null;
        showSaving(false);
        Toast.makeText(this, R.string.toast_secret_save_failed, Toast.LENGTH_SHORT).show();
    }

    private void confirmDelete() {
        SecurityScreenUtil.show(this, new MaterialAlertDialogBuilder(this)
                .setIcon(R.drawable.ic_delete)
                .setTitle(getString(R.string.dialog_title_delete_secret, existingSecret.getName()))
                .setMessage(R.string.dialog_message_delete_secret)
                .setPositiveButton(R.string.dialog_button_delete, (dialog, which) -> deleteSecret())
                .setNegativeButton(R.string.dialog_button_cancel, null));
    }

    private void deleteSecret() {
        String secretId = existingSecret.getId();
        AppExecutors.getInstance().diskIO().execute(() -> {
            new SecretActions(getApplicationContext()).delete(secretId);
            AppExecutors.getInstance().mainThread(this::finish);
        });
    }

    private static String textOf(TextInputEditText editText) {
        Editable editable = editText.getText();
        return editable == null ? "" : editable.toString().trim();
    }

    private static int parsePositiveInt(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static int indexOfUnit(Secret.IntervalUnit unit) {
        for (int i = 0; i < INTERVAL_UNITS.length; i++) {
            if (INTERVAL_UNITS[i] == unit) {
                return i;
            }
        }
        return 0;
    }
}
