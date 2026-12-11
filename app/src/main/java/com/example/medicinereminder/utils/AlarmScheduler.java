package com.example.medicinereminder.utils;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.example.medicinereminder.database.DatabaseHelper;
import com.example.medicinereminder.model.Medicine;
import com.example.medicinereminder.model.MedicineSchedule;
import com.example.medicinereminder.receiver.ReminderReceiver;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Schedules, snoozes, and cancels medicine reminder alarms using AlarmManager.
 */
public final class AlarmScheduler {

    public static final String EXTRA_IS_SNOOZE = "extra_is_snooze";
    private static final int SNOOZE_REQUEST_OFFSET = 100000;

    private AlarmScheduler() {
    }

    public static boolean canScheduleExactAlarms(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            return alarmManager != null && alarmManager.canScheduleExactAlarms();
        }
        return true;
    }

    public static void scheduleMedicineAlarms(Context context, Medicine medicine, List<MedicineSchedule> schedules) {
        if (medicine == null || schedules == null) {
            return;
        }
        for (MedicineSchedule schedule : schedules) {
            if (medicine.isActive() && schedule.isEnabled()) {
                scheduleNextAlarm(context, medicine, schedule);
            } else {
                cancelScheduleAlarm(context, schedule.getScheduleId());
            }
        }
    }

    public static void scheduleNextAlarm(Context context, Medicine medicine, MedicineSchedule schedule) {
        if (medicine == null || schedule == null || !medicine.isActive() || !schedule.isEnabled()) {
            return;
        }

        DatabaseHelper db = DatabaseHelper.getInstance(context);
        if (!db.getBooleanSetting(DatabaseHelper.KEY_NOTIFICATIONS_ENABLED, true)) {
            cancelScheduleAlarm(context, schedule.getScheduleId());
            return;
        }

        Calendar nextTrigger = computeNextTriggerTime(medicine, schedule, Calendar.getInstance());
        if (nextTrigger == null) {
            cancelScheduleAlarm(context, schedule.getScheduleId());
            return;
        }

        String scheduledDatetime = new SimpleDateFormat(DateTimeUtils.DATETIME_24_FORMAT, Locale.US)
                .format(nextTrigger.getTime());

        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra(NotificationHelper.EXTRA_MEDICINE_ID, medicine.getMedicineId());
        intent.putExtra(NotificationHelper.EXTRA_SCHEDULE_ID, schedule.getScheduleId());
        intent.putExtra(NotificationHelper.EXTRA_MEDICINE_NAME, medicine.getMedicineName());
        intent.putExtra(NotificationHelper.EXTRA_DOSAGE, medicine.getDosage());
        intent.putExtra(NotificationHelper.EXTRA_REMINDER_TIME, schedule.getReminderTime());
        intent.putExtra(NotificationHelper.EXTRA_SCHEDULED_DATETIME, scheduledDatetime);
        intent.putExtra(EXTRA_IS_SNOOZE, false);

        int requestCode = (int) schedule.getScheduleId();
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        setExactOrFallback(context, nextTrigger.getTimeInMillis(), pendingIntent);
    }

    public static void scheduleSnoozeAlarm(
            Context context,
            long medicineId,
            long scheduleId,
            String medicineName,
            String dosage,
            String reminderTime,
            String scheduledDatetime,
            int snoozeMinutes
    ) {
        long triggerMillis = System.currentTimeMillis() + (snoozeMinutes * 60L * 1000L);

        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra(NotificationHelper.EXTRA_MEDICINE_ID, medicineId);
        intent.putExtra(NotificationHelper.EXTRA_SCHEDULE_ID, scheduleId);
        intent.putExtra(NotificationHelper.EXTRA_MEDICINE_NAME, medicineName);
        intent.putExtra(NotificationHelper.EXTRA_DOSAGE, dosage);
        intent.putExtra(NotificationHelper.EXTRA_REMINDER_TIME, reminderTime);
        intent.putExtra(NotificationHelper.EXTRA_SCHEDULED_DATETIME, scheduledDatetime);
        intent.putExtra(EXTRA_IS_SNOOZE, true);

        int requestCode = SNOOZE_REQUEST_OFFSET + (int) scheduleId;
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        setExactOrFallback(context, triggerMillis, pendingIntent);
    }

    public static void cancelScheduleAlarm(Context context, long scheduleId) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }
        Intent intent = new Intent(context, ReminderReceiver.class);
        PendingIntent regularPi = PendingIntent.getBroadcast(
                context,
                (int) scheduleId,
                intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
        );
        if (regularPi != null) {
            alarmManager.cancel(regularPi);
            regularPi.cancel();
        }

        PendingIntent snoozePi = PendingIntent.getBroadcast(
                context,
                SNOOZE_REQUEST_OFFSET + (int) scheduleId,
                intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
        );
        if (snoozePi != null) {
            alarmManager.cancel(snoozePi);
            snoozePi.cancel();
        }
    }

    public static void cancelMedicineAlarms(Context context, List<MedicineSchedule> schedules) {
        if (schedules == null) {
            return;
        }
        for (MedicineSchedule schedule : schedules) {
            cancelScheduleAlarm(context, schedule.getScheduleId());
        }
    }

    public static void rescheduleAllActiveAlarms(Context context) {
        DatabaseHelper db = DatabaseHelper.getInstance(context);
        List<MedicineSchedule> allSchedules = db.getAllSchedules();
        for (MedicineSchedule s : allSchedules) {
            cancelScheduleAlarm(context, s.getScheduleId());
        }

        if (!db.getBooleanSetting(DatabaseHelper.KEY_NOTIFICATIONS_ENABLED, true)) {
            return;
        }

        List<MedicineSchedule> enabled = db.getAllEnabledSchedules();
        for (MedicineSchedule schedule : enabled) {
            Medicine medicine = db.getMedicineById(schedule.getMedicineId());
            if (medicine != null && medicine.isActive()) {
                scheduleNextAlarm(context, medicine, schedule);
            }
        }
    }

    public static Calendar computeNextTriggerTime(Medicine medicine, MedicineSchedule schedule, Calendar now) {
        String[] hm = schedule.getReminderTime().split(":");
        if (hm.length != 2) {
            return null;
        }
        int hour;
        int minute;
        try {
            hour = Integer.parseInt(hm[0]);
            minute = Integer.parseInt(hm[1]);
        } catch (NumberFormatException e) {
            return null;
        }

        SimpleDateFormat dateFmt = new SimpleDateFormat(DateTimeUtils.DATE_FORMAT, Locale.US);
        Calendar candidate = (Calendar) now.clone();
        candidate.set(Calendar.HOUR_OF_DAY, hour);
        candidate.set(Calendar.MINUTE, minute);
        candidate.set(Calendar.SECOND, 0);
        candidate.set(Calendar.MILLISECOND, 0);

        if (candidate.getTimeInMillis() <= now.getTimeInMillis()) {
            candidate.add(Calendar.DAY_OF_YEAR, 1);
        }

        for (int i = 0; i < 366; i++) {
            String dateStr = dateFmt.format(candidate.getTime());
            int dayOfWeek = candidate.get(Calendar.DAY_OF_WEEK);
            if (DateTimeUtils.isDateWithinRange(dateStr, medicine.getStartDate(), medicine.getEndDate())
                    && DateTimeUtils.isDayInRepeatDays(dayOfWeek, schedule.getRepeatDays())) {
                return candidate;
            }
            candidate.add(Calendar.DAY_OF_YEAR, 1);
        }
        return null;
    }

    private static void setExactOrFallback(Context context, long triggerAtMillis, PendingIntent pendingIntent) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }
        if (canScheduleExactAlarms(context)) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
        }
    }
}
