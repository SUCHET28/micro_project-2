package com.example.medicinereminder.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.medicinereminder.database.DatabaseHelper;
import com.example.medicinereminder.model.DoseHistory;
import com.example.medicinereminder.utils.AlarmScheduler;
import com.example.medicinereminder.utils.AppExecutors;
import com.example.medicinereminder.utils.DateTimeUtils;
import com.example.medicinereminder.utils.NotificationHelper;

/**
 * Handles notification action buttons: Mark as Taken, Snooze, and Dismiss.
 * Dismissing a notification never marks a dose as Taken.
 */
public class DoseActionReceiver extends BroadcastReceiver {

    public static final String ACTION_MARK_TAKEN = "com.example.medicinereminder.ACTION_MARK_TAKEN";
    public static final String ACTION_SNOOZE = "com.example.medicinereminder.ACTION_SNOOZE";
    public static final String ACTION_DISMISS = "com.example.medicinereminder.ACTION_DISMISS";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) {
            return;
        }
        final String action = intent.getAction();
        final int notificationId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIFICATION_ID, -1);
        final long medicineId = intent.getLongExtra(NotificationHelper.EXTRA_MEDICINE_ID, -1);
        final long scheduleId = intent.getLongExtra(NotificationHelper.EXTRA_SCHEDULE_ID, -1);
        final String medicineName = intent.getStringExtra(NotificationHelper.EXTRA_MEDICINE_NAME);
        final String dosage = intent.getStringExtra(NotificationHelper.EXTRA_DOSAGE);
        final String reminderTime = intent.getStringExtra(NotificationHelper.EXTRA_REMINDER_TIME);
        final String scheduledDatetime = intent.getStringExtra(NotificationHelper.EXTRA_SCHEDULED_DATETIME);

        if (notificationId != -1) {
            NotificationHelper.cancelNotification(context, notificationId);
        }

        if (ACTION_DISMISS.equals(action)) {
            // Explicitly do NOT mark the dose as Taken on dismiss.
            return;
        }

        final PendingResult pendingResult = goAsync();
        final Context appContext = context.getApplicationContext();

        AppExecutors.getInstance().executeDiskIO(() -> {
            try {
                if (medicineId <= 0 || scheduledDatetime == null) {
                    return;
                }
                DatabaseHelper db = DatabaseHelper.getInstance(appContext);

                if (ACTION_MARK_TAKEN.equals(action)) {
                    db.updateDoseStatusByMedicineAndTime(
                            medicineId,
                            scheduledDatetime,
                            DoseHistory.STATUS_TAKEN,
                            DateTimeUtils.getCurrentDateTimeString()
                    );
                } else if (ACTION_SNOOZE.equals(action)) {
                    db.updateDoseStatusByMedicineAndTime(
                            medicineId,
                            scheduledDatetime,
                            DoseHistory.STATUS_SNOOZED,
                            ""
                    );
                    int snoozeMinutes = db.getIntSetting(DatabaseHelper.KEY_SNOOZE_DURATION, 10);
                    AlarmScheduler.scheduleSnoozeAlarm(
                            appContext,
                            medicineId,
                            scheduleId,
                            medicineName != null ? medicineName : "Medicine",
                            dosage != null ? dosage : "",
                            reminderTime != null ? reminderTime : "08:00",
                            scheduledDatetime,
                            snoozeMinutes
                    );
                }
            } finally {
                pendingResult.finish();
            }
        });
    }
}
