package com.mowtiie.keyheimer.util;

public final class PreferenceKeys {

    private PreferenceKeys() {
    }

    public static final String KEY_SORT_ORDER = "pref_sort_order";
    public static final String KEY_THEME_MODE = "pref_theme_mode";
    public static final String KEY_THEME_CONTRAST = "pref_theme_contrast";
    public static final String KEY_DYNAMIC_COLOR = "pref_dynamic_color";
    public static final String KEY_SECURITY_SCREEN = "pref_security_screen";
    public static final String KEY_BIOMETRIC_ENABLED = "pref_biometric_enabled";
    public static final String KEY_APP_LOCK = "pref_app_lock";
    public static final String KEY_APP_LOCK_PASSWORD_HASH = "pref_app_lock_password_hash";
    public static final String KEY_APP_LOCK_PASSWORD_SALT = "pref_app_lock_password_salt";
    public static final String KEY_APP_LOCK_PASSWORD_ITERATIONS = "pref_app_lock_password_iterations";
    public static final String KEY_EXACT_ALARMS = "pref_exact_alarms";
    public static final String KEY_LOCK_TIMEOUT = "pref_lock_timeout";
    public static final String KEY_NOTIFICATIONS = "pref_notifications";
    public static final String KEY_BACKUP_EXPORT = "pref_export";
    public static final String KEY_BACKUP_IMPORT = "pref_import";
    public static final String KEY_ABOUT = "pref_about";
    public static final String KEY_EXACT_ALARM_PROMPT_DISMISSED = "exact_alarm_prompt_dismissed";
    public static final String KEY_LOCK_FAILED_ATTEMPTS = "lock_failed_attempts";
    public static final String KEY_LOCK_BLOCKED_UNTIL = "lock_blocked_until";

    public static final String THEME_MODE_LIGHT = "light";
    public static final String THEME_MODE_DARK = "dark";
    public static final String THEME_MODE_SYSTEM = "system";

    public static final String CONTRAST_STANDARD = "standard";
    public static final String CONTRAST_MEDIUM = "medium";
    public static final String CONTRAST_HIGH = "high";

    public static final String LOCK_TIMEOUT_IMMEDIATELY = "immediately";
    public static final String LOCK_TIMEOUT_30S = "30s";
    public static final String LOCK_TIMEOUT_1M = "1m";
    public static final String LOCK_TIMEOUT_5M = "5m";
    public static final String LOCK_TIMEOUT_15M = "15m";
    public static final String LOCK_TIMEOUT_NEVER = "never";
}