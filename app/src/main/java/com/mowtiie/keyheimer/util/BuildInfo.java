package com.mowtiie.keyheimer.util;

import android.content.Context;
import android.content.pm.PackageManager;

public final class BuildInfo {

    private BuildInfo() {
    }

    public static String versionName(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "";
        }
    }
}
