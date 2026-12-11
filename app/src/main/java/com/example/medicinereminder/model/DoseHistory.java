package com.example.medicinereminder.model;

/**
 * Represents a single scheduled dose and its intake tracking status.
 */
public class DoseHistory {
    public static final String STATUS_PENDING = "Pending";
    public static final String STATUS_TAKEN = "Taken";
    public static final String STATUS_MISSED = "Missed";
    public static final String STATUS_SNOOZED = "Snoozed";

    private long doseId;
    private long medicineId;
    private String scheduledDatetime;   // yyyy-MM-dd HH:mm
    private String actualTakenDatetime; // yyyy-MM-dd HH:mm or empty
    private String status;

    // Joined display fields from Medicines table
    private String medicineName;
    private String dosage;
    private String instructions;
    private String medicineType;

    public DoseHistory() {
    }

    public DoseHistory(long doseId, long medicineId, String scheduledDatetime,
                       String actualTakenDatetime, String status) {
        this.doseId = doseId;
        this.medicineId = medicineId;
        this.scheduledDatetime = scheduledDatetime;
        this.actualTakenDatetime = actualTakenDatetime;
        this.status = status;
    }

    public long getDoseId() {
        return doseId;
    }

    public void setDoseId(long doseId) {
        this.doseId = doseId;
    }

    public long getMedicineId() {
        return medicineId;
    }

    public void setMedicineId(long medicineId) {
        this.medicineId = medicineId;
    }

    public String getScheduledDatetime() {
        return scheduledDatetime;
    }

    public void setScheduledDatetime(String scheduledDatetime) {
        this.scheduledDatetime = scheduledDatetime;
    }

    public String getActualTakenDatetime() {
        return actualTakenDatetime;
    }

    public void setActualTakenDatetime(String actualTakenDatetime) {
        this.actualTakenDatetime = actualTakenDatetime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMedicineName() {
        return medicineName;
    }

    public void setMedicineName(String medicineName) {
        this.medicineName = medicineName;
    }

    public String getDosage() {
        return dosage;
    }

    public void setDosage(String dosage) {
        this.dosage = dosage;
    }

    public String getInstructions() {
        return instructions;
    }

    public void setInstructions(String instructions) {
        this.instructions = instructions;
    }

    public String getMedicineType() {
        return medicineType;
    }

    public void setMedicineType(String medicineType) {
        this.medicineType = medicineType;
    }
}
