package com.example.medicinereminder.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.medicinereminder.model.DoseHistory;
import com.example.medicinereminder.model.Medicine;
import com.example.medicinereminder.model.MedicineSchedule;
import com.example.medicinereminder.model.TodayDoseItem;
import com.example.medicinereminder.utils.DateTimeUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * SQLiteOpenHelper managing Medicines, MedicineSchedules, DoseHistory, and Settings tables.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    public static final String DATABASE_NAME = "medicine_reminder.db";
    public static final int DATABASE_VERSION = 1;

    // Tables
    public static final String TABLE_MEDICINES = "Medicines";
    public static final String TABLE_SCHEDULES = "MedicineSchedules";
    public static final String TABLE_DOSE_HISTORY = "DoseHistory";
    public static final String TABLE_SETTINGS = "Settings";

    // Medicines columns
    public static final String COL_MED_ID = "medicine_id";
    public static final String COL_MED_NAME = "medicine_name";
    public static final String COL_MED_TYPE = "medicine_type";
    public static final String COL_DOSAGE = "dosage";
    public static final String COL_FREQUENCY = "frequency";
    public static final String COL_START_DATE = "start_date";
    public static final String COL_END_DATE = "end_date";
    public static final String COL_INSTRUCTIONS = "instructions";
    public static final String COL_NOTES = "notes";
    public static final String COL_IS_ACTIVE = "is_active";

    // MedicineSchedules columns
    public static final String COL_SCHEDULE_ID = "schedule_id";
    public static final String COL_REMINDER_TIME = "reminder_time";
    public static final String COL_REPEAT_DAYS = "repeat_days";
    public static final String COL_IS_ENABLED = "is_enabled";

    // DoseHistory columns
    public static final String COL_DOSE_ID = "dose_id";
    public static final String COL_SCHEDULED_DATETIME = "scheduled_datetime";
    public static final String COL_ACTUAL_TAKEN_DATETIME = "actual_taken_datetime";
    public static final String COL_STATUS = "status";

    // Settings columns
    public static final String COL_SETTING_ID = "setting_id";
    public static final String COL_SETTING_NAME = "setting_name";
    public static final String COL_SETTING_VALUE = "setting_value";

    // Setting keys
    public static final String KEY_NOTIFICATIONS_ENABLED = "notifications_enabled";
    public static final String KEY_SOUND_ENABLED = "sound_enabled";
    public static final String KEY_VIBRATION_ENABLED = "vibration_enabled";
    public static final String KEY_SNOOZE_DURATION = "snooze_duration";
    public static final String KEY_TIME_FORMAT = "time_format";

    private static volatile DatabaseHelper instance;

    public static DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (DatabaseHelper.class) {
                if (instance == null) {
                    instance = new DatabaseHelper(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createMedicines = "CREATE TABLE " + TABLE_MEDICINES + " ("
                + COL_MED_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_MED_NAME + " TEXT NOT NULL, "
                + COL_MED_TYPE + " TEXT NOT NULL, "
                + COL_DOSAGE + " TEXT NOT NULL, "
                + COL_FREQUENCY + " TEXT NOT NULL, "
                + COL_START_DATE + " TEXT NOT NULL, "
                + COL_END_DATE + " TEXT, "
                + COL_INSTRUCTIONS + " TEXT, "
                + COL_NOTES + " TEXT, "
                + COL_IS_ACTIVE + " INTEGER NOT NULL DEFAULT 1"
                + ")";

        String createSchedules = "CREATE TABLE " + TABLE_SCHEDULES + " ("
                + COL_SCHEDULE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_MED_ID + " INTEGER NOT NULL, "
                + COL_REMINDER_TIME + " TEXT NOT NULL, "
                + COL_REPEAT_DAYS + " TEXT NOT NULL, "
                + COL_IS_ENABLED + " INTEGER NOT NULL DEFAULT 1, "
                + "FOREIGN KEY(" + COL_MED_ID + ") REFERENCES " + TABLE_MEDICINES + "(" + COL_MED_ID + ") ON DELETE CASCADE"
                + ")";

        String createDoseHistory = "CREATE TABLE " + TABLE_DOSE_HISTORY + " ("
                + COL_DOSE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_MED_ID + " INTEGER NOT NULL, "
                + COL_SCHEDULED_DATETIME + " TEXT NOT NULL, "
                + COL_ACTUAL_TAKEN_DATETIME + " TEXT, "
                + COL_STATUS + " TEXT NOT NULL, "
                + "UNIQUE(" + COL_MED_ID + ", " + COL_SCHEDULED_DATETIME + "), "
                + "FOREIGN KEY(" + COL_MED_ID + ") REFERENCES " + TABLE_MEDICINES + "(" + COL_MED_ID + ") ON DELETE CASCADE"
                + ")";

        String createSettings = "CREATE TABLE " + TABLE_SETTINGS + " ("
                + COL_SETTING_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_SETTING_NAME + " TEXT UNIQUE NOT NULL, "
                + COL_SETTING_VALUE + " TEXT NOT NULL"
                + ")";

        db.execSQL(createMedicines);
        db.execSQL(createSchedules);
        db.execSQL(createDoseHistory);
        db.execSQL(createSettings);

        seedDefaultSettings(db);
    }

    private void seedDefaultSettings(SQLiteDatabase db) {
        insertSettingInternal(db, KEY_NOTIFICATIONS_ENABLED, "true");
        insertSettingInternal(db, KEY_SOUND_ENABLED, "true");
        insertSettingInternal(db, KEY_VIBRATION_ENABLED, "true");
        insertSettingInternal(db, KEY_SNOOZE_DURATION, "10");
        insertSettingInternal(db, KEY_TIME_FORMAT, "12");
    }

    private void insertSettingInternal(SQLiteDatabase db, String name, String value) {
        ContentValues cv = new ContentValues();
        cv.put(COL_SETTING_NAME, name);
        cv.put(COL_SETTING_VALUE, value);
        db.insertWithOnConflict(TABLE_SETTINGS, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Safe incremental upgrades for future schema versions without dropping user data.
        if (oldVersion < 1) {
            onCreate(db);
        }
    }

    // ==================== MEDICINES & SCHEDULES CRUD ====================

    public long insertMedicineWithSchedules(Medicine medicine, List<MedicineSchedule> schedules) {
        SQLiteDatabase db = getWritableDatabase();
        long medicineId = -1;
        db.beginTransaction();
        try {
            ContentValues medValues = toMedicineValues(medicine);
            medicineId = db.insertOrThrow(TABLE_MEDICINES, null, medValues);
            medicine.setMedicineId(medicineId);

            for (MedicineSchedule schedule : schedules) {
                schedule.setMedicineId(medicineId);
                ContentValues schValues = toScheduleValues(schedule);
                long scheduleId = db.insertOrThrow(TABLE_SCHEDULES, null, schValues);
                schedule.setScheduleId(scheduleId);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return medicineId;
    }

    public boolean updateMedicineWithSchedules(Medicine medicine, List<MedicineSchedule> schedules) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues medValues = toMedicineValues(medicine);
            int rows = db.update(TABLE_MEDICINES, medValues, COL_MED_ID + "=?",
                    new String[]{String.valueOf(medicine.getMedicineId())});

            db.delete(TABLE_SCHEDULES, COL_MED_ID + "=?",
                    new String[]{String.valueOf(medicine.getMedicineId())});

            for (MedicineSchedule schedule : schedules) {
                schedule.setMedicineId(medicine.getMedicineId());
                ContentValues schValues = toScheduleValues(schedule);
                long scheduleId = db.insertOrThrow(TABLE_SCHEDULES, null, schValues);
                schedule.setScheduleId(scheduleId);
            }
            db.setTransactionSuccessful();
            return rows > 0;
        } finally {
            db.endTransaction();
        }
    }

    public Medicine getMedicineById(long medicineId) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_MEDICINES, null, COL_MED_ID + "=?",
                new String[]{String.valueOf(medicineId)}, null, null, null)) {
            if (c.moveToFirst()) {
                return readMedicine(c);
            }
        }
        return null;
    }

    public List<Medicine> getAllMedicines() {
        List<Medicine> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_MEDICINES, null, null, null, null, null,
                COL_IS_ACTIVE + " DESC, " + COL_MED_NAME + " COLLATE NOCASE ASC")) {
            while (c.moveToNext()) {
                list.add(readMedicine(c));
            }
        }
        return list;
    }

    public int getActiveMedicineCount() {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_MEDICINES + " WHERE " + COL_IS_ACTIVE + "=1", null)) {
            if (c.moveToFirst()) {
                return c.getInt(0);
            }
        }
        return 0;
    }

    public void setMedicineActive(long medicineId, boolean active) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_IS_ACTIVE, active ? 1 : 0);
        db.update(TABLE_MEDICINES, cv, COL_MED_ID + "=?", new String[]{String.valueOf(medicineId)});
    }

    public void deleteMedicine(long medicineId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_MEDICINES, COL_MED_ID + "=?", new String[]{String.valueOf(medicineId)});
    }

    public List<MedicineSchedule> getSchedulesForMedicine(long medicineId) {
        List<MedicineSchedule> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_SCHEDULES, null, COL_MED_ID + "=?",
                new String[]{String.valueOf(medicineId)}, null, null, COL_REMINDER_TIME + " ASC")) {
            while (c.moveToNext()) {
                list.add(readSchedule(c));
            }
        }
        return list;
    }

    public List<MedicineSchedule> getAllEnabledSchedules() {
        List<MedicineSchedule> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String sql = "SELECT s.* FROM " + TABLE_SCHEDULES + " s "
                + "INNER JOIN " + TABLE_MEDICINES + " m ON s." + COL_MED_ID + "=m." + COL_MED_ID + " "
                + "WHERE s." + COL_IS_ENABLED + "=1 AND m." + COL_IS_ACTIVE + "=1 "
                + "ORDER BY s." + COL_REMINDER_TIME + " ASC";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                list.add(readSchedule(c));
            }
        }
        return list;
    }

    public List<MedicineSchedule> getAllSchedules() {
        List<MedicineSchedule> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_SCHEDULES, null, null, null, null, null, null)) {
            while (c.moveToNext()) {
                list.add(readSchedule(c));
            }
        }
        return list;
    }

    public void setScheduleEnabled(long scheduleId, boolean enabled) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_IS_ENABLED, enabled ? 1 : 0);
        db.update(TABLE_SCHEDULES, cv, COL_SCHEDULE_ID + "=?", new String[]{String.valueOf(scheduleId)});
    }

    // ==================== DOSE TRACKING & HISTORY ====================

    /**
     * Marks any Pending or Snoozed doses scheduled more than 60 minutes ago as Missed.
     */
    public void markPastPendingDosesAsMissed() {
        String cutoff = DateTimeUtils.subtractMinutesFromDateTime(DateTimeUtils.getCurrentDateTimeString(), 60);
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_STATUS, DoseHistory.STATUS_MISSED);
        db.update(TABLE_DOSE_HISTORY, cv,
                "(" + COL_STATUS + "=? OR " + COL_STATUS + "=?) AND " + COL_SCHEDULED_DATETIME + " < ?",
                new String[]{DoseHistory.STATUS_PENDING, DoseHistory.STATUS_SNOOZED, cutoff});
    }

    public long ensureDoseRecord(long medicineId, String scheduledDatetime, String defaultStatus) {
        SQLiteDatabase db = getWritableDatabase();
        try (Cursor c = db.query(TABLE_DOSE_HISTORY, new String[]{COL_DOSE_ID},
                COL_MED_ID + "=? AND " + COL_SCHEDULED_DATETIME + "=?",
                new String[]{String.valueOf(medicineId), scheduledDatetime}, null, null, null)) {
            if (c.moveToFirst()) {
                return c.getLong(0);
            }
        }

        ContentValues cv = new ContentValues();
        cv.put(COL_MED_ID, medicineId);
        cv.put(COL_SCHEDULED_DATETIME, scheduledDatetime);
        cv.put(COL_ACTUAL_TAKEN_DATETIME, "");
        cv.put(COL_STATUS, defaultStatus);
        return db.insertWithOnConflict(TABLE_DOSE_HISTORY, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }

    public void updateDoseStatus(long doseId, String status, String actualTakenDatetime) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_STATUS, status);
        cv.put(COL_ACTUAL_TAKEN_DATETIME, actualTakenDatetime != null ? actualTakenDatetime : "");
        db.update(TABLE_DOSE_HISTORY, cv, COL_DOSE_ID + "=?", new String[]{String.valueOf(doseId)});
    }

    public void updateDoseStatusByMedicineAndTime(long medicineId, String scheduledDatetime,
                                                  String status, String actualTakenDatetime) {
        long doseId = ensureDoseRecord(medicineId, scheduledDatetime, status);
        if (doseId > 0) {
            updateDoseStatus(doseId, status, actualTakenDatetime);
        }
    }

    /**
     * Builds today's scheduled dose items, ensuring DoseHistory rows exist for today's active schedules.
     */
    public List<TodayDoseItem> getTodayDoses() {
        markPastPendingDosesAsMissed();

        String today = DateTimeUtils.getTodayDateString();
        int todayDayOfWeek = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        List<TodayDoseItem> items = new ArrayList<>();

        List<Medicine> medicines = getAllMedicines();
        SQLiteDatabase db = getReadableDatabase();

        for (Medicine med : medicines) {
            if (!med.isActive()) {
                continue;
            }
            if (!DateTimeUtils.isDateWithinRange(today, med.getStartDate(), med.getEndDate())) {
                continue;
            }
            List<MedicineSchedule> schedules = getSchedulesForMedicine(med.getMedicineId());
            for (MedicineSchedule sch : schedules) {
                if (!sch.isEnabled() || !DateTimeUtils.isDayInRepeatDays(todayDayOfWeek, sch.getRepeatDays())) {
                    continue;
                }
                String scheduledDatetime = today + " " + sch.getReminderTime();
                long doseId = ensureDoseRecord(med.getMedicineId(), scheduledDatetime, DoseHistory.STATUS_PENDING);

                String status = DoseHistory.STATUS_PENDING;
                try (Cursor c = db.query(TABLE_DOSE_HISTORY, new String[]{COL_STATUS},
                        COL_DOSE_ID + "=?", new String[]{String.valueOf(doseId)}, null, null, null)) {
                    if (c.moveToFirst()) {
                        status = c.getString(0);
                    }
                }

                items.add(new TodayDoseItem(
                        med.getMedicineId(),
                        sch.getScheduleId(),
                        doseId,
                        med.getMedicineName(),
                        med.getDosage(),
                        med.getInstructions(),
                        sch.getReminderTime(),
                        scheduledDatetime,
                        status
                ));
            }
        }

        items.sort((a, b) -> a.getReminderTime().compareTo(b.getReminderTime()));
        return items;
    }

    public List<DoseHistory> getDoseHistoryFiltered(long medicineIdFilter, String dateFilter) {
        markPastPendingDosesAsMissed();
        List<DoseHistory> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        StringBuilder sql = new StringBuilder();
        sql.append("SELECT d.*, m.").append(COL_MED_NAME)
                .append(", m.").append(COL_DOSAGE)
                .append(", m.").append(COL_INSTRUCTIONS)
                .append(", m.").append(COL_MED_TYPE)
                .append(" FROM ").append(TABLE_DOSE_HISTORY).append(" d ")
                .append("INNER JOIN ").append(TABLE_MEDICINES).append(" m ")
                .append("ON d.").append(COL_MED_ID).append("=m.").append(COL_MED_ID)
                .append(" WHERE 1=1");

        List<String> args = new ArrayList<>();
        if (medicineIdFilter > 0) {
            sql.append(" AND d.").append(COL_MED_ID).append("=?");
            args.add(String.valueOf(medicineIdFilter));
        }
        if (dateFilter != null && !dateFilter.trim().isEmpty()) {
            sql.append(" AND d.").append(COL_SCHEDULED_DATETIME).append(" LIKE ?");
            args.add(dateFilter.trim() + "%");
        }
        sql.append(" ORDER BY d.").append(COL_SCHEDULED_DATETIME).append(" DESC");

        try (Cursor c = db.rawQuery(sql.toString(), args.toArray(new String[0]))) {
            while (c.moveToNext()) {
                DoseHistory item = new DoseHistory();
                item.setDoseId(c.getLong(c.getColumnIndexOrThrow(COL_DOSE_ID)));
                item.setMedicineId(c.getLong(c.getColumnIndexOrThrow(COL_MED_ID)));
                item.setScheduledDatetime(c.getString(c.getColumnIndexOrThrow(COL_SCHEDULED_DATETIME)));
                item.setActualTakenDatetime(c.getString(c.getColumnIndexOrThrow(COL_ACTUAL_TAKEN_DATETIME)));
                item.setStatus(c.getString(c.getColumnIndexOrThrow(COL_STATUS)));
                item.setMedicineName(c.getString(c.getColumnIndexOrThrow(COL_MED_NAME)));
                item.setDosage(c.getString(c.getColumnIndexOrThrow(COL_DOSAGE)));
                item.setInstructions(c.getString(c.getColumnIndexOrThrow(COL_INSTRUCTIONS)));
                item.setMedicineType(c.getString(c.getColumnIndexOrThrow(COL_MED_TYPE)));
                list.add(item);
            }
        }
        return list;
    }

    public void clearAllRecords() {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE_DOSE_HISTORY, null, null);
            db.delete(TABLE_SCHEDULES, null, null);
            db.delete(TABLE_MEDICINES, null, null);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // ==================== SETTINGS CRUD ====================

    public String getSetting(String name, String defaultValue) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_SETTINGS, new String[]{COL_SETTING_VALUE},
                COL_SETTING_NAME + "=?", new String[]{name}, null, null, null)) {
            if (c.moveToFirst()) {
                return c.getString(0);
            }
        }
        return defaultValue;
    }

    public boolean getBooleanSetting(String name, boolean defaultValue) {
        return Boolean.parseBoolean(getSetting(name, String.valueOf(defaultValue)));
    }

    public int getIntSetting(String name, int defaultValue) {
        try {
            return Integer.parseInt(getSetting(name, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public void setSetting(String name, String value) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_SETTING_NAME, name);
        cv.put(COL_SETTING_VALUE, value);
        db.insertWithOnConflict(TABLE_SETTINGS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // ==================== MAPPERS ====================

    private ContentValues toMedicineValues(Medicine m) {
        ContentValues cv = new ContentValues();
        cv.put(COL_MED_NAME, m.getMedicineName());
        cv.put(COL_MED_TYPE, m.getMedicineType());
        cv.put(COL_DOSAGE, m.getDosage());
        cv.put(COL_FREQUENCY, m.getFrequency());
        cv.put(COL_START_DATE, m.getStartDate());
        cv.put(COL_END_DATE, m.getEndDate() != null ? m.getEndDate() : "");
        cv.put(COL_INSTRUCTIONS, m.getInstructions() != null ? m.getInstructions() : "");
        cv.put(COL_NOTES, m.getNotes() != null ? m.getNotes() : "");
        cv.put(COL_IS_ACTIVE, m.isActive() ? 1 : 0);
        return cv;
    }

    private ContentValues toScheduleValues(MedicineSchedule s) {
        ContentValues cv = new ContentValues();
        cv.put(COL_MED_ID, s.getMedicineId());
        cv.put(COL_REMINDER_TIME, s.getReminderTime());
        cv.put(COL_REPEAT_DAYS, s.getRepeatDays());
        cv.put(COL_IS_ENABLED, s.isEnabled() ? 1 : 0);
        return cv;
    }

    private Medicine readMedicine(Cursor c) {
        return new Medicine(
                c.getLong(c.getColumnIndexOrThrow(COL_MED_ID)),
                c.getString(c.getColumnIndexOrThrow(COL_MED_NAME)),
                c.getString(c.getColumnIndexOrThrow(COL_MED_TYPE)),
                c.getString(c.getColumnIndexOrThrow(COL_DOSAGE)),
                c.getString(c.getColumnIndexOrThrow(COL_FREQUENCY)),
                c.getString(c.getColumnIndexOrThrow(COL_START_DATE)),
                c.getString(c.getColumnIndexOrThrow(COL_END_DATE)),
                c.getString(c.getColumnIndexOrThrow(COL_INSTRUCTIONS)),
                c.getString(c.getColumnIndexOrThrow(COL_NOTES)),
                c.getInt(c.getColumnIndexOrThrow(COL_IS_ACTIVE)) == 1
        );
    }

    private MedicineSchedule readSchedule(Cursor c) {
        return new MedicineSchedule(
                c.getLong(c.getColumnIndexOrThrow(COL_SCHEDULE_ID)),
                c.getLong(c.getColumnIndexOrThrow(COL_MED_ID)),
                c.getString(c.getColumnIndexOrThrow(COL_REMINDER_TIME)),
                c.getString(c.getColumnIndexOrThrow(COL_REPEAT_DAYS)),
                c.getInt(c.getColumnIndexOrThrow(COL_IS_ENABLED)) == 1
        );
    }
}
