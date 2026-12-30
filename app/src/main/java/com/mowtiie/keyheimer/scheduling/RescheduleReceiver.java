package com.mowtiie.keyheimer.scheduling;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.mowtiie.keyheimer.data.SecretActions;
import com.mowtiie.keyheimer.util.AppExecutors;


public class RescheduleReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        boolean timeZoneChanged = Intent.ACTION_TIMEZONE_CHANGED.equals(action);
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
                && !timeZoneChanged) {
            return;
        }

        Context appContext = context.getApplicationContext();
        PendingResult result = goAsync();
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                new SecretActions(appContext).rescheduleAll(timeZoneChanged);
            } finally {
                result.finish();
            }
        });
    }
}
