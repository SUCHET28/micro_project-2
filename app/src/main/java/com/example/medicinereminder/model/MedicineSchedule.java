package com.example.medicinereminder.model;

/**
 * Represents a scheduled reminder time for a medicine.
 */
public class MedicineSchedule {
    private long scheduleId;
    private long medicineId;
    private String reminderTime; // Canonical 24h HH:mm
    private String repeatDays;   // Comma-separated Calendar.DAY_OF_WEEK (1=Sun .. 7=Sat)
    private boolean isEnabled;

    public MedicineSchedule() {
        this.repeatDays = "1,2,3,4,5,6,7";
        this.isEnabled = true;
    }

    public MedicineSchedule(long scheduleId, long medicineId, String reminderTime,
                            String repeatDays, boolean isEnabled) {
        this.scheduleId = scheduleId;
        this.medicineId = medicineId;
        this.reminderTime = reminderTime;
        this.repeatDays = repeatDays;
        this.isEnabled = isEnabled;
    }

    public long getScheduleId() {
        return scheduleId;
    }

    public void setScheduleId(long scheduleId) {
        this.scheduleId = scheduleId;
    }

    public long getMedicineId() {
        return medicineId;
    }

    public void setMedicineId(long medicineId) {
        this.medicineId = medicineId;
    }

    public String getReminderTime() {
        return reminderTime;
    }

    public void setReminderTime(String reminderTime) {
        this.reminderTime = reminderTime;
    }

    public String getRepeatDays() {
        return repeatDays;
    }

    public void setRepeatDays(String repeatDays) {
        this.repeatDays = repeatDays;
    }

    public boolean isEnabled() {
        return isEnabled;
    }

    public void setEnabled(boolean enabled) {
        isEnabled = enabled;
    }
}
