package com.mowtiie.keyheimer.util;

public final class HintCheck {

    private HintCheck() {
    }

    /** True if the whole passphrase appears in the hint, ignoring case and spaces. */
    public static boolean revealsPassphrase(String hint, char[] passphrase) {
        if (hint == null || passphrase.length == 0) {
            return false;
        }
        char[] needle = new char[passphrase.length];
        int length = 0;
        for (char c : passphrase) {
            if (!Character.isWhitespace(c)) {
                needle[length++] = Character.toLowerCase(c);
            }
        }
        StringBuilder haystack = new StringBuilder();
        for (int i = 0; i < hint.length(); i++) {
            char c = hint.charAt(i);
            if (!Character.isWhitespace(c)) {
                haystack.append(Character.toLowerCase(c));
            }
        }
        boolean found = false;
        for (int start = 0; length > 0 && start + length <= haystack.length() && !found; start++) {
            int matched = 0;
            while (matched < length && haystack.charAt(start + matched) == needle[matched]) {
                matched++;
            }
            found = matched == length;
        }
        java.util.Arrays.fill(needle, '\0');
        return found;
    }
}
