package com.mowtiie.keyheimer.util;

public final class PreferenceKeys {

    private PreferenceKeys() {
    }

    public static final String KEY_SORT_ORDER = "pref_sort_order";
    public static final String KEY_THEME_MODE = "pref_theme_mode";
    public static final String KEY_THEME_CONTRAST = "pref_theme_contrast";
    public static final String KEY_DYNAMIC_COLOR = "pref_dynamic_color";
    public static final String KEY_SECURITY_SCREEN = "pref_security_screen";
    public static final String KEY_APP_LOCK_ENABLED = "pref_app_lock_enabled";
    public static final String KEY_LOCK_REMOVED_NOTICE = "lock_removed_notice";
    public static final String KEY_LOCK_TIMEOUT = "pref_lock_timeout";
    public static final String KEY_BACKUP_EXPORT = "pref_export";
    public static final String KEY_BACKUP_IMPORT = "pref_import";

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

    // Written by 1.2 and earlier, when the lock had its own password. Read once, then deleted.
    static final String LEGACY_PASSWORD_HASH = "pref_app_lock_password_hash";
    static final String LEGACY_BIOMETRIC_ENABLED = "pref_biometric_enabled";
    static final String[] LEGACY_LOCK_KEYS = {
            LEGACY_PASSWORD_HASH, LEGACY_BIOMETRIC_ENABLED, "pref_app_lock_password_salt",
            "pref_app_lock_password_iterations", "lock_failed_attempts", "lock_blocked_until"
    };
}
