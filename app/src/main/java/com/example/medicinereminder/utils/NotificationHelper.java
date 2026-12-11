package com.example.medicinereminder.utils;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.example.medicinereminder.MainActivity;
import com.example.medicinereminder.R;
import com.example.medicinereminder.database.DatabaseHelper;
import com.example.medicinereminder.receiver.DoseActionReceiver;

/**
 * Manages NotificationChannels (Android 8+) and builds medicine reminder notifications
 * with Mark as Taken, Snooze, and Dismiss actions.
 */
public final class NotificationHelper {

    public static final String EXTRA_MEDICINE_ID = "extra_medicine_id";
    public static final String EXTRA_SCHEDULE_ID = "extra_schedule_id";
    public static final String EXTRA_SCHEDULED_DATETIME = "extra_scheduled_datetime";
    public static final String EXTRA_NOTIFICATION_ID = "extra_notification_id";
    public static final String EXTRA_MEDICINE_NAME = "extra_medicine_name";
    public static final String EXTRA_DOSAGE = "extra_dosage";
    public static final String EXTRA_REMINDER_TIME = "extra_reminder_time";

    private NotificationHelper() {
    }

    public static boolean hasNotificationPermission(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    public static void ensureNotificationChannel(Context context, boolean soundEnabled, boolean vibrationEnabled) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }
        String channelId = getChannelId(soundEnabled, vibrationEnabled);
        if (manager.getNotificationChannel(channelId) != null) {
            return;
        }

        int importance = NotificationManager.IMPORTANCE_HIGH;
        NotificationChannel channel = new NotificationChannel(
                channelId,
                context.getString(R.string.notification_channel_name),
                importance
        );
        channel.setDescription(context.getString(R.string.notification_channel_desc));
        channel.enableVibration(vibrationEnabled);
        if (vibrationEnabled) {
            channel.setVibrationPattern(new long[]{0, 300, 200, 300});
        } else {
            channel.setVibrationPattern(null);
        }
        if (soundEnabled) {
            AudioAttributes audioAttrs = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            channel.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), audioAttrs);
        } else {
            channel.setSound(null, null);
        }

        manager.createNotificationChannel(channel);
    }

    public static String getChannelId(boolean soundEnabled, boolean vibrationEnabled) {
        if (soundEnabled && vibrationEnabled) {
            return "med_reminder_sv";
        } else if (soundEnabled) {
            return "med_reminder_s";
        } else if (vibrationEnabled) {
            return "med_reminder_v";
        }
        return "med_reminder_silent";
    }

    public static int buildNotificationId(long medicineId, String scheduledDatetime) {
        int hash = (medicineId + "_" + (scheduledDatetime != null ? scheduledDatetime : "")).hashCode();
        return Math.abs(hash == Integer.MIN_VALUE ? 1 : hash);
    }

    public static void showReminderNotification(
            Context context,
            long medicineId,
            long scheduleId,
            String medicineName,
            String dosage,
            String reminderTime24,
            String scheduledDatetime
    ) {
        DatabaseHelper db = DatabaseHelper.getInstance(context);
        if (!db.getBooleanSetting(DatabaseHelper.KEY_NOTIFICATIONS_ENABLED, true)) {
            return;
        }
        if (!hasNotificationPermission(context)) {
            return;
        }

        boolean soundEnabled = db.getBooleanSetting(DatabaseHelper.KEY_SOUND_ENABLED, true);
        boolean vibrationEnabled = db.getBooleanSetting(DatabaseHelper.KEY_VIBRATION_ENABLED, true);
        boolean is24Hour = "24".equals(db.getSetting(DatabaseHelper.KEY_TIME_FORMAT, "12"));

        ensureNotificationChannel(context, soundEnabled, vibrationEnabled);
        String channelId = getChannelId(soundEnabled, vibrationEnabled);

        int notificationId = buildNotificationId(medicineId, scheduledDatetime);
        String displayTime = DateTimeUtils.formatTimeForDisplay(reminderTime24, is24Hour);

        Intent openAppIntent = new Intent(context, MainActivity.class);
        openAppIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        PendingIntent takenIntent = createActionPendingIntent(
                context, DoseActionReceiver.ACTION_MARK_TAKEN,
                notificationId * 10 + 1,
                medicineId, scheduleId, medicineName, dosage, reminderTime24, scheduledDatetime, notificationId
        );
        PendingIntent snoozeIntent = createActionPendingIntent(
                context, DoseActionReceiver.ACTION_SNOOZE,
                notificationId * 10 + 2,
                medicineId, scheduleId, medicineName, dosage, reminderTime24, scheduledDatetime, notificationId
        );
        PendingIntent dismissIntent = createActionPendingIntent(
                context, DoseActionReceiver.ACTION_DISMISS,
                notificationId * 10 + 3,
                medicineId, scheduleId, medicineName, dosage, reminderTime24, scheduledDatetime, notificationId
        );

        String contentText = dosage + " • Scheduled for " + displayTime;

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_medication)
                .setContentTitle("Time for " + medicineName)
                .setContentText(contentText)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(contentText))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .addAction(R.drawable.ic_check, context.getString(R.string.mark_taken), takenIntent)
                .addAction(R.drawable.ic_alarm, context.getString(R.string.snooze), snoozeIntent)
                .addAction(0, context.getString(R.string.dismiss), dismissIntent);

        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.notify(notificationId, builder.build());
        }
    }

    public static void cancelNotification(Context context, int notificationId) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.cancel(notificationId);
        }
    }

    private static PendingIntent createActionPendingIntent(
            Context context,
            String action,
            int requestCode,
            long medicineId,
            long scheduleId,
            String medicineName,
            String dosage,
            String reminderTime24,
            String scheduledDatetime,
            int notificationId
    ) {
        Intent intent = new Intent(context, DoseActionReceiver.class);
        intent.setAction(action);
        intent.putExtra(EXTRA_MEDICINE_ID, medicineId);
        intent.putExtra(EXTRA_SCHEDULE_ID, scheduleId);
        intent.putExtra(EXTRA_MEDICINE_NAME, medicineName);
        intent.putExtra(EXTRA_DOSAGE, dosage);
        intent.putExtra(EXTRA_REMINDER_TIME, reminderTime24);
        intent.putExtra(EXTRA_SCHEDULED_DATETIME, scheduledDatetime);
        intent.putExtra(EXTRA_NOTIFICATION_ID, notificationId);

        return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
