package com.example.medicinereminder.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.medicinereminder.database.DatabaseHelper;
import com.example.medicinereminder.model.DoseHistory;
import com.example.medicinereminder.model.Medicine;
import com.example.medicinereminder.model.MedicineSchedule;
import com.example.medicinereminder.utils.AlarmScheduler;
import com.example.medicinereminder.utils.AppExecutors;
import com.example.medicinereminder.utils.NotificationHelper;

import java.util.List;

/**
 * Receives scheduled AlarmManager broadcasts, posts the reminder notification,
 * and schedules the next valid occurrence.
 */
public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        final PendingResult pendingResult = goAsync();
        final Context appContext = context.getApplicationContext();

        final long medicineId = intent.getLongExtra(NotificationHelper.EXTRA_MEDICINE_ID, -1);
        final long scheduleId = intent.getLongExtra(NotificationHelper.EXTRA_SCHEDULE_ID, -1);
        final String scheduledDatetime = intent.getStringExtra(NotificationHelper.EXTRA_SCHEDULED_DATETIME);
        final String reminderTime = intent.getStringExtra(NotificationHelper.EXTRA_REMINDER_TIME);
        final boolean isSnooze = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_SNOOZE, false);

        AppExecutors.getInstance().executeDiskIO(() -> {
            try {
                if (medicineId <= 0 || scheduleId <= 0 || scheduledDatetime == null) {
                    return;
                }
                DatabaseHelper db = DatabaseHelper.getInstance(appContext);
                Medicine medicine = db.getMedicineById(medicineId);
                if (medicine == null || !medicine.isActive()) {
                    return;
                }

                MedicineSchedule targetSchedule = null;
                List<MedicineSchedule> schedules = db.getSchedulesForMedicine(medicineId);
                for (MedicineSchedule s : schedules) {
                    if (s.getScheduleId() == scheduleId) {
                        targetSchedule = s;
                        break;
                    }
                }
                if (targetSchedule == null || !targetSchedule.isEnabled()) {
                    return;
                }

                // Prevent duplicate notification if dose is already marked Taken
                long doseId = db.ensureDoseRecord(medicineId, scheduledDatetime, DoseHistory.STATUS_PENDING);
                List<DoseHistory> matches = db.getDoseHistoryFiltered(medicineId, scheduledDatetime.substring(0, 10));
                String currentStatus = DoseHistory.STATUS_PENDING;
                for (DoseHistory d : matches) {
                    if (d.getDoseId() == doseId || scheduledDatetime.equals(d.getScheduledDatetime())) {
                        currentStatus = d.getStatus();
                        break;
                    }
                }

                if (!DoseHistory.STATUS_TAKEN.equals(currentStatus)) {
                    NotificationHelper.showReminderNotification(
                            appContext,
                            medicineId,
                            scheduleId,
                            medicine.getMedicineName(),
                            medicine.getDosage(),
                            reminderTime != null ? reminderTime : targetSchedule.getReminderTime(),
                            scheduledDatetime
                    );
                }

                if (!isSnooze) {
                    AlarmScheduler.scheduleNextAlarm(appContext, medicine, targetSchedule);
                }
            } finally {
                pendingResult.finish();
            }
        });
    }
}
