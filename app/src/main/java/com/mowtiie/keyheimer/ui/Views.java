package com.mowtiie.keyheimer.ui;

import android.text.Editable;
import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public final class Views {

    private Views() {
    }

    /** Copies typed text without ever making a String of it, so it can be wiped after use. */
    public static char[] charsOf(Editable editable) {
        if (editable == null || editable.length() == 0) {
            return new char[0];
        }
        char[] chars = new char[editable.length()];
        editable.getChars(0, editable.length(), chars, 0);
        return chars;
    }

    /** For edge-to-edge screens made of an app bar over one scrolling view. */
    public static void applySystemBarInsets(View root, View appBar, View content) {
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            appBar.setPadding(bars.left, bars.top, bars.right, 0);
            content.setPadding(bars.left, 0, bars.right, bars.bottom);
            return windowInsets;
        });
    }
}
