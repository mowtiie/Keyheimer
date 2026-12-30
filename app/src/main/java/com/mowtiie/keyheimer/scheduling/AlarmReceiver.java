package com.mowtiie.keyheimer.scheduling;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.mowtiie.keyheimer.data.SecretActions;
import com.mowtiie.keyheimer.util.AppExecutors;

public class AlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String secretId = intent.getStringExtra(ReminderScheduler.EXTRA_SECRET_ID);
        if (secretId == null) {
            return;
        }

        Context appContext = context.getApplicationContext();
        PendingResult result = goAsync();
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                new SecretActions(appContext).fire(secretId);
            } finally {
                result.finish();
            }
        });
    }
}
