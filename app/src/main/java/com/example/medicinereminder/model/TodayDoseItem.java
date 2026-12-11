package com.example.medicinereminder.model;

/**
 * View-model combining medicine, schedule, and today's dose status for the Dashboard.
 */
public class TodayDoseItem {
    private final long medicineId;
    private final long scheduleId;
    private final long doseId;
    private final String medicineName;
    private final String dosage;
    private final String instructions;
    private final String reminderTime; // HH:mm
    private final String scheduledDatetime; // yyyy-MM-dd HH:mm
    private final String status;

    public TodayDoseItem(long medicineId, long scheduleId, long doseId, String medicineName,
                         String dosage, String instructions, String reminderTime,
                         String scheduledDatetime, String status) {
        this.medicineId = medicineId;
        this.scheduleId = scheduleId;
        this.doseId = doseId;
        this.medicineName = medicineName;
        this.dosage = dosage;
        this.instructions = instructions;
        this.reminderTime = reminderTime;
        this.scheduledDatetime = scheduledDatetime;
        this.status = status;
    }

    public long getMedicineId() {
        return medicineId;
    }

    public long getScheduleId() {
        return scheduleId;
    }

    public long getDoseId() {
        return doseId;
    }

    public String getMedicineName() {
        return medicineName;
    }

    public String getDosage() {
        return dosage;
    }

    public String getInstructions() {
        return instructions;
    }

    public String getReminderTime() {
        return reminderTime;
    }

    public String getScheduledDatetime() {
        return scheduledDatetime;
    }

    public String getStatus() {
        return status;
    }
}
