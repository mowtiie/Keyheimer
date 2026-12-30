package com.mowtiie.keyheimer.scheduling;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.mowtiie.keyheimer.R;
import com.mowtiie.keyheimer.data.Secret;
import com.mowtiie.keyheimer.ui.activities.MainActivity;

public final class NotificationHelper {

    private static final String CHANNEL_ID = "keyheimer_reminders";

    private NotificationHelper() {
    }

    public static void showReminder(Context context, Secret secret) {
        ensureChannel(context);

        Intent verifyIntent = new Intent(context, MainActivity.class);
        verifyIntent.putExtra(MainActivity.EXTRA_VERIFY_SECRET_ID, secret.getId());
        // Clears what is above the list, so there is never a second list or a sheet hidden under the lock.
        verifyIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                secret.getId().hashCode(),
                verifyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_keyheimer)
                .setContentTitle(context.getString(R.string.notification_recall_title))
                .setContentText(String.format(context.getString(R.string.notification_recall_content), secret.getName()))
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(new NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_notification_keyheimer)
                        .setContentTitle(context.getString(R.string.notification_recall_title))
                        .build())
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(contentIntent);

        NotificationManager manager = context.getSystemService(NotificationManager.class);
        manager.notify(secret.getId().hashCode(), builder.build());
    }

    public static void cancelReminder(Context context, String secretId) {
        context.getSystemService(NotificationManager.class).cancel(secretId.hashCode());
    }

    private static void ensureChannel(Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, context.getString(R.string.notification_channel_name), NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription(context.getString(R.string.notification_channel_description));
            manager.createNotificationChannel(channel);
        }
    }

    public static boolean canShowReminders(Context context) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            return false;
        }
        NotificationChannel channel = context.getSystemService(NotificationManager.class)
                .getNotificationChannel(CHANNEL_ID);
        return channel == null || channel.getImportance() != NotificationManager.IMPORTANCE_NONE;
    }
}