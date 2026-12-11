package com.example.medicinereminder;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.medicinereminder.database.DatabaseHelper;
import com.example.medicinereminder.model.Medicine;
import com.example.medicinereminder.model.MedicineSchedule;
import com.example.medicinereminder.utils.AlarmScheduler;
import com.example.medicinereminder.utils.AppExecutors;
import com.example.medicinereminder.utils.DateTimeUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.List;

/**
 * Displays detailed information about a medicine, its reminder schedules,
 * and allows toggling individual reminders, pausing/resuming, editing, or deleting.
 */
public class MedicineDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_MEDICINE_ID = "extra_medicine_id";

    private long medicineId;
    private Medicine currentMedicine;
    private List<MedicineSchedule> currentSchedules;

    private TextView tvDetailName;
    private TextView tvDetailStatus;
    private TextView tvDetailTypeDosage;
    private TextView tvDetailFrequency;
    private TextView tvDetailDates;
    private TextView tvDetailInstructions;
    private TextView tvDetailNotes;
    private LinearLayout layoutDetailSchedules;
    private MaterialButton btnEditMedicine;
    private MaterialButton btnToggleActive;
    private MaterialButton btnDeleteMedicine;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_medicine_details);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        toolbar.setNavigationOnClickListener(v -> finish());

        medicineId = getIntent().getLongExtra(EXTRA_MEDICINE_ID, -1);
        if (medicineId <= 0) {
            finish();
            return;
        }

        tvDetailName = findViewById(R.id.tvDetailName);
        tvDetailStatus = findViewById(R.id.tvDetailStatus);
        tvDetailTypeDosage = findViewById(R.id.tvDetailTypeDosage);
        tvDetailFrequency = findViewById(R.id.tvDetailFrequency);
        tvDetailDates = findViewById(R.id.tvDetailDates);
        tvDetailInstructions = findViewById(R.id.tvDetailInstructions);
        tvDetailNotes = findViewById(R.id.tvDetailNotes);
        layoutDetailSchedules = findViewById(R.id.layoutDetailSchedules);
        btnEditMedicine = findViewById(R.id.btnEditMedicine);
        btnToggleActive = findViewById(R.id.btnToggleActive);
        btnDeleteMedicine = findViewById(R.id.btnDeleteMedicine);

        btnEditMedicine.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddMedicineActivity.class);
            intent.putExtra(AddMedicineActivity.EXTRA_MEDICINE_ID, medicineId);
            startActivity(intent);
        });

        btnToggleActive.setOnClickListener(v -> toggleActiveState());
        btnDeleteMedicine.setOnClickListener(v -> confirmDelete());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDetails();
    }

    private void loadDetails() {
        AppExecutors.getInstance().executeDiskIO(() -> {
            DatabaseHelper db = DatabaseHelper.getInstance(this);
            Medicine med = db.getMedicineById(medicineId);
            List<MedicineSchedule> schedules = db.getSchedulesForMedicine(medicineId);
            boolean is24Hour = "24".equals(db.getSetting(DatabaseHelper.KEY_TIME_FORMAT, "12"));

            AppExecutors.getInstance().postMain(() -> {
                if (med == null) {
                    finish();
                    return;
                }
                currentMedicine = med;
                currentSchedules = schedules;
                bindDetails(med, schedules, is24Hour);
            });
        });
    }

    private void bindDetails(Medicine med, List<MedicineSchedule> schedules, boolean is24Hour) {
        tvDetailName.setText(med.getMedicineName());
        tvDetailTypeDosage.setText(med.getMedicineType() + " • " + med.getDosage());
        tvDetailFrequency.setText("Frequency: " + med.getFrequency());

        String dateRange = "Duration: " + med.getStartDate()
                + (med.getEndDate() != null && !med.getEndDate().isEmpty() ? " to " + med.getEndDate() : " (Ongoing)");
        tvDetailDates.setText(dateRange);
        tvDetailInstructions.setText("Instructions: " + (med.getInstructions() != null ? med.getInstructions() : "None"));

        if (med.getNotes() != null && !med.getNotes().trim().isEmpty()) {
            tvDetailNotes.setVisibility(View.VISIBLE);
            tvDetailNotes.setText("Notes: " + med.getNotes());
        } else {
            tvDetailNotes.setVisibility(View.GONE);
        }

        if (med.isActive()) {
            tvDetailStatus.setText("Active");
            tvDetailStatus.setTextColor(ContextCompat.getColor(this, R.color.colorStatusTaken));
            btnToggleActive.setText(R.string.pause);
        } else {
            tvDetailStatus.setText("Paused");
            tvDetailStatus.setTextColor(ContextCompat.getColor(this, R.color.colorPaused));
            btnToggleActive.setText(R.string.resume);
        }

        layoutDetailSchedules.removeAllViews();
        for (MedicineSchedule schedule : schedules) {
            SwitchMaterial sw = new SwitchMaterial(this);
            String label = DateTimeUtils.formatTimeForDisplay(schedule.getReminderTime(), is24Hour)
                    + "  (" + DateTimeUtils.formatRepeatDaysSummary(schedule.getRepeatDays()) + ")";
            sw.setText(label);
            sw.setChecked(schedule.isEnabled());
            sw.setPadding(8, 12, 8, 12);
            sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
                schedule.setEnabled(isChecked);
                AppExecutors.getInstance().executeDiskIO(() -> {
                    DatabaseHelper db = DatabaseHelper.getInstance(this);
                    db.setScheduleEnabled(schedule.getScheduleId(), isChecked);
                    if (isChecked && currentMedicine.isActive()) {
                        AlarmScheduler.scheduleNextAlarm(this, currentMedicine, schedule);
                    } else {
                        AlarmScheduler.cancelScheduleAlarm(this, schedule.getScheduleId());
                    }
                });
            });
            layoutDetailSchedules.addView(sw);
        }
    }

    private void toggleActiveState() {
        if (currentMedicine == null) {
            return;
        }
        boolean nextActive = !currentMedicine.isActive();
        AppExecutors.getInstance().executeDiskIO(() -> {
            DatabaseHelper db = DatabaseHelper.getInstance(this);
            db.setMedicineActive(medicineId, nextActive);
            currentMedicine.setActive(nextActive);
            if (nextActive) {
                AlarmScheduler.scheduleMedicineAlarms(this, currentMedicine, currentSchedules);
            } else {
                AlarmScheduler.cancelMedicineAlarms(this, currentSchedules);
            }
            AppExecutors.getInstance().postMain(() -> {
                Toast.makeText(this, nextActive ? "Medicine resumed" : "Medicine paused", Toast.LENGTH_SHORT).show();
                loadDetails();
            });
        });
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_confirm_title)
                .setMessage(R.string.delete_confirm_message)
                .setPositiveButton(R.string.delete, (dialog, which) -> deleteMedicine())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void deleteMedicine() {
        AppExecutors.getInstance().executeDiskIO(() -> {
            DatabaseHelper db = DatabaseHelper.getInstance(this);
            List<MedicineSchedule> schedules = db.getSchedulesForMedicine(medicineId);
            AlarmScheduler.cancelMedicineAlarms(this, schedules);
            db.deleteMedicine(medicineId);
            AppExecutors.getInstance().postMain(() -> {
                Toast.makeText(this, "Medicine deleted", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }
}
