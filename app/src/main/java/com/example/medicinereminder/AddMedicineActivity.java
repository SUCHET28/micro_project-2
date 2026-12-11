package com.example.medicinereminder;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.medicinereminder.database.DatabaseHelper;
import com.example.medicinereminder.model.Medicine;
import com.example.medicinereminder.model.MedicineSchedule;
import com.example.medicinereminder.utils.AlarmScheduler;
import com.example.medicinereminder.utils.AppExecutors;
import com.example.medicinereminder.utils.DateTimeUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Activity for adding a new medicine or editing an existing medicine and its reminder schedules.
 */
public class AddMedicineActivity extends AppCompatActivity {

    public static final String EXTRA_MEDICINE_ID = "extra_medicine_id";

    private static final String[] MEDICINE_TYPES = {"Tablet", "Capsule", "Syrup", "Injection", "Drops", "Other"};
    private static final String[] FREQUENCIES = {"Once daily", "Twice daily", "Three times daily", "Custom"};
    private static final String[] INSTRUCTIONS = {"Before food", "After food", "With food", "Other"};

    private TextInputEditText etMedicineName;
    private Spinner spinnerMedicineType;
    private TextInputEditText etDosage;
    private Spinner spinnerFrequency;
    private TextInputEditText etStartDate;
    private TextInputEditText etEndDate;
    private LinearLayout layoutReminderTimes;
    private Spinner spinnerInstructions;
    private TextInputEditText etNotes;
    private MaterialButton btnSaveMedicine;

    private CheckBox cbSun, cbMon, cbTue, cbWed, cbThu, cbFri, cbSat;

    private final List<String> reminderTimes24 = new ArrayList<>();
    private long editingMedicineId = -1;
    private boolean is24HourFormat = false;
    private boolean suppressFrequencyAutoFill = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_medicine);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        toolbar.setNavigationOnClickListener(v -> finish());

        etMedicineName = findViewById(R.id.etMedicineName);
        spinnerMedicineType = findViewById(R.id.spinnerMedicineType);
        etDosage = findViewById(R.id.etDosage);
        spinnerFrequency = findViewById(R.id.spinnerFrequency);
        etStartDate = findViewById(R.id.etStartDate);
        etEndDate = findViewById(R.id.etEndDate);
        layoutReminderTimes = findViewById(R.id.layoutReminderTimes);
        spinnerInstructions = findViewById(R.id.spinnerInstructions);
        etNotes = findViewById(R.id.etNotes);
        btnSaveMedicine = findViewById(R.id.btnSaveMedicine);

        cbSun = findViewById(R.id.cbSun);
        cbMon = findViewById(R.id.cbMon);
        cbTue = findViewById(R.id.cbTue);
        cbWed = findViewById(R.id.cbWed);
        cbThu = findViewById(R.id.cbThu);
        cbFri = findViewById(R.id.cbFri);
        cbSat = findViewById(R.id.cbSat);

        setupSpinners();
        setupDatePickers();

        MaterialButton btnAddTime = findViewById(R.id.btnAddReminderTime);
        btnAddTime.setOnClickListener(v -> openTimePicker());
        btnSaveMedicine.setOnClickListener(v -> saveMedicine());

        editingMedicineId = getIntent().getLongExtra(EXTRA_MEDICINE_ID, -1);

        AppExecutors.getInstance().executeDiskIO(() -> {
            DatabaseHelper db = DatabaseHelper.getInstance(this);
            is24HourFormat = "24".equals(db.getSetting(DatabaseHelper.KEY_TIME_FORMAT, "12"));

            if (editingMedicineId > 0) {
                Medicine med = db.getMedicineById(editingMedicineId);
                List<MedicineSchedule> schedules = db.getSchedulesForMedicine(editingMedicineId);
                AppExecutors.getInstance().postMain(() -> {
                    toolbar.setTitle(R.string.title_edit_medicine);
                    btnSaveMedicine.setText(R.string.update_medicine);
                    if (med != null) {
                        populateForEdit(med, schedules);
                    }
                });
            } else {
                AppExecutors.getInstance().postMain(() -> {
                    etStartDate.setText(DateTimeUtils.getTodayDateString());
                    reminderTimes24.add("08:00");
                    renderReminderTimes();
                });
            }
        });
    }

    private void setupSpinners() {
        spinnerMedicineType.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, MEDICINE_TYPES));
        spinnerFrequency.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, FREQUENCIES));
        spinnerInstructions.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, INSTRUCTIONS));

        spinnerFrequency.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (suppressFrequencyAutoFill) {
                    suppressFrequencyAutoFill = false;
                    return;
                }
                String freq = FREQUENCIES[position];
                if ("Once daily".equals(freq)) {
                    reminderTimes24.clear();
                    reminderTimes24.add("08:00");
                    renderReminderTimes();
                } else if ("Twice daily".equals(freq)) {
                    reminderTimes24.clear();
                    reminderTimes24.add("08:00");
                    reminderTimes24.add("20:00");
                    renderReminderTimes();
                } else if ("Three times daily".equals(freq)) {
                    reminderTimes24.clear();
                    reminderTimes24.add("08:00");
                    reminderTimes24.add("14:00");
                    reminderTimes24.add("20:00");
                    renderReminderTimes();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupDatePickers() {
        etStartDate.setOnClickListener(v -> showDatePicker(etStartDate, false));
        etEndDate.setOnClickListener(v -> showDatePicker(etEndDate, true));
    }

    private void showDatePicker(TextInputEditText target, boolean allowClear) {
        Calendar cal = Calendar.getInstance();
        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    String formatted = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                    target.setText(formatted);
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        );
        if (allowClear) {
            dialog.setButton(DatePickerDialog.BUTTON_NEUTRAL, "Clear", (d, which) -> target.setText(""));
        }
        dialog.show();
    }

    private void openTimePicker() {
        Calendar cal = Calendar.getInstance();
        TimePickerDialog dialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    String time24 = String.format(Locale.US, "%02d:%02d", hourOfDay, minute);
                    if (!reminderTimes24.contains(time24)) {
                        reminderTimes24.add(time24);
                        Collections.sort(reminderTimes24);
                        renderReminderTimes();
                    } else {
                        Toast.makeText(this, "This reminder time is already added.", Toast.LENGTH_SHORT).show();
                    }
                },
                cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE),
                is24HourFormat
        );
        dialog.show();
    }

    private void renderReminderTimes() {
        layoutReminderTimes.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < reminderTimes24.size(); i++) {
            final int index = i;
            String time24 = reminderTimes24.get(i);
            View row = inflater.inflate(R.layout.item_reminder_time, layoutReminderTimes, false);
            TextView tvTime = row.findViewById(R.id.tvReminderTimeValue);
            MaterialButton btnRemove = row.findViewById(R.id.btnRemoveTime);

            tvTime.setText(DateTimeUtils.formatTimeForDisplay(time24, is24HourFormat));
            btnRemove.setOnClickListener(v -> {
                if (reminderTimes24.size() <= 1) {
                    Toast.makeText(this, "At least one reminder time is required.", Toast.LENGTH_SHORT).show();
                    return;
                }
                reminderTimes24.remove(index);
                renderReminderTimes();
            });
            layoutReminderTimes.addView(row);
        }
    }

    private void populateForEdit(Medicine med, List<MedicineSchedule> schedules) {
        suppressFrequencyAutoFill = true;
        etMedicineName.setText(med.getMedicineName());
        etDosage.setText(med.getDosage());
        etStartDate.setText(med.getStartDate());
        etEndDate.setText(med.getEndDate());
        etNotes.setText(med.getNotes());

        selectSpinnerItem(spinnerMedicineType, MEDICINE_TYPES, med.getMedicineType());
        selectSpinnerItem(spinnerFrequency, FREQUENCIES, med.getFrequency());
        selectSpinnerItem(spinnerInstructions, INSTRUCTIONS, med.getInstructions());

        reminderTimes24.clear();
        String repeatDays = "1,2,3,4,5,6,7";
        for (MedicineSchedule s : schedules) {
            if (!reminderTimes24.contains(s.getReminderTime())) {
                reminderTimes24.add(s.getReminderTime());
            }
            repeatDays = s.getRepeatDays();
        }
        if (reminderTimes24.isEmpty()) {
            reminderTimes24.add("08:00");
        }
        Collections.sort(reminderTimes24);
        renderReminderTimes();

        cbSun.setChecked(DateTimeUtils.isDayInRepeatDays(Calendar.SUNDAY, repeatDays));
        cbMon.setChecked(DateTimeUtils.isDayInRepeatDays(Calendar.MONDAY, repeatDays));
        cbTue.setChecked(DateTimeUtils.isDayInRepeatDays(Calendar.TUESDAY, repeatDays));
        cbWed.setChecked(DateTimeUtils.isDayInRepeatDays(Calendar.WEDNESDAY, repeatDays));
        cbThu.setChecked(DateTimeUtils.isDayInRepeatDays(Calendar.THURSDAY, repeatDays));
        cbFri.setChecked(DateTimeUtils.isDayInRepeatDays(Calendar.FRIDAY, repeatDays));
        cbSat.setChecked(DateTimeUtils.isDayInRepeatDays(Calendar.SATURDAY, repeatDays));
    }

    private void selectSpinnerItem(Spinner spinner, String[] items, String value) {
        if (value == null) {
            return;
        }
        for (int i = 0; i < items.length; i++) {
            if (items[i].equalsIgnoreCase(value)) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    private String collectRepeatDaysCsv() {
        List<String> days = new ArrayList<>();
        if (cbSun.isChecked()) days.add(String.valueOf(Calendar.SUNDAY));
        if (cbMon.isChecked()) days.add(String.valueOf(Calendar.MONDAY));
        if (cbTue.isChecked()) days.add(String.valueOf(Calendar.TUESDAY));
        if (cbWed.isChecked()) days.add(String.valueOf(Calendar.WEDNESDAY));
        if (cbThu.isChecked()) days.add(String.valueOf(Calendar.THURSDAY));
        if (cbFri.isChecked()) days.add(String.valueOf(Calendar.FRIDAY));
        if (cbSat.isChecked()) days.add(String.valueOf(Calendar.SATURDAY));
        return String.join(",", days);
    }

    private void saveMedicine() {
        String name = etMedicineName.getText() != null ? etMedicineName.getText().toString().trim() : "";
        String dosage = etDosage.getText() != null ? etDosage.getText().toString().trim() : "";
        String startDate = etStartDate.getText() != null ? etStartDate.getText().toString().trim() : "";
        String endDate = etEndDate.getText() != null ? etEndDate.getText().toString().trim() : "";
        String notes = etNotes.getText() != null ? etNotes.getText().toString().trim() : "";

        if (name.isEmpty()) {
            etMedicineName.setError("Medicine name is required");
            etMedicineName.requestFocus();
            return;
        }
        if (dosage.isEmpty()) {
            etDosage.setError("Dosage is required");
            etDosage.requestFocus();
            return;
        }
        if (startDate.isEmpty()) {
            Toast.makeText(this, "Please select a start date.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!endDate.isEmpty() && endDate.compareTo(startDate) < 0) {
            Toast.makeText(this, "End date cannot be before start date.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (reminderTimes24.isEmpty()) {
            Toast.makeText(this, "Add at least one reminder time.", Toast.LENGTH_SHORT).show();
            return;
        }
        String repeatDays = collectRepeatDaysCsv();
        if (repeatDays.isEmpty()) {
            Toast.makeText(this, "Select at least one repeat day.", Toast.LENGTH_SHORT).show();
            return;
        }

        Medicine medicine = new Medicine();
        medicine.setMedicineName(name);
        medicine.setMedicineType(spinnerMedicineType.getSelectedItem().toString());
        medicine.setDosage(dosage);
        medicine.setFrequency(spinnerFrequency.getSelectedItem().toString());
        medicine.setStartDate(startDate);
        medicine.setEndDate(endDate);
        medicine.setInstructions(spinnerInstructions.getSelectedItem().toString());
        medicine.setNotes(notes);
        medicine.setActive(true);

        List<MedicineSchedule> schedules = new ArrayList<>();
        for (String time24 : reminderTimes24) {
            schedules.add(new MedicineSchedule(0, 0, time24, repeatDays, true));
        }

        btnSaveMedicine.setEnabled(false);

        AppExecutors.getInstance().executeDiskIO(() -> {
            DatabaseHelper db = DatabaseHelper.getInstance(this);
            if (editingMedicineId > 0) {
                Medicine existing = db.getMedicineById(editingMedicineId);
                List<MedicineSchedule> oldSchedules = db.getSchedulesForMedicine(editingMedicineId);
                AlarmScheduler.cancelMedicineAlarms(this, oldSchedules);

                medicine.setMedicineId(editingMedicineId);
                if (existing != null) {
                    medicine.setActive(existing.isActive());
                }
                db.updateMedicineWithSchedules(medicine, schedules);
            } else {
                db.insertMedicineWithSchedules(medicine, schedules);
            }

            AlarmScheduler.scheduleMedicineAlarms(this, medicine, schedules);

            AppExecutors.getInstance().postMain(() -> {
                Toast.makeText(this,
                        editingMedicineId > 0 ? "Medicine updated" : "Medicine saved",
                        Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }
}
