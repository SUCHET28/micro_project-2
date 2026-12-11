package com.example.medicinereminder;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.medicinereminder.database.DatabaseHelper;
import com.example.medicinereminder.model.MedicineSchedule;
import com.example.medicinereminder.utils.AlarmScheduler;
import com.example.medicinereminder.utils.AppExecutors;
import com.example.medicinereminder.utils.NavigationHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.List;

/**
 * Settings screen for notification preferences, snooze duration, time format, and clearing records.
 */
public class SettingsActivity extends AppCompatActivity {

    private static final String[] SNOOZE_LABELS = {"5 minutes", "10 minutes", "15 minutes", "30 minutes"};
    private static final int[] SNOOZE_VALUES = {5, 10, 15, 30};

    private SwitchMaterial switchNotifications;
    private SwitchMaterial switchSound;
    private SwitchMaterial switchVibration;
    private Spinner spinnerSnoozeDuration;
    private RadioGroup rgTimeFormat;
    private RadioButton rb12Hour;
    private RadioButton rb24Hour;

    private boolean isBinding = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        switchNotifications = findViewById(R.id.switchNotifications);
        switchSound = findViewById(R.id.switchSound);
        switchVibration = findViewById(R.id.switchVibration);
        spinnerSnoozeDuration = findViewById(R.id.spinnerSnoozeDuration);
        rgTimeFormat = findViewById(R.id.rgTimeFormat);
        rb12Hour = findViewById(R.id.rb12Hour);
        rb24Hour = findViewById(R.id.rb24Hour);
        MaterialButton btnClearAll = findViewById(R.id.btnClearAllRecords);

        spinnerSnoozeDuration.setAdapter(new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, SNOOZE_LABELS));

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);
        NavigationHelper.setupBottomNavigation(this, bottomNav, R.id.nav_settings);

        loadSettings();
        setupListeners();
        btnClearAll.setOnClickListener(v -> confirmClearAll());
    }

    private void loadSettings() {
        AppExecutors.getInstance().executeDiskIO(() -> {
            DatabaseHelper db = DatabaseHelper.getInstance(this);
            boolean notifications = db.getBooleanSetting(DatabaseHelper.KEY_NOTIFICATIONS_ENABLED, true);
            boolean sound = db.getBooleanSetting(DatabaseHelper.KEY_SOUND_ENABLED, true);
            boolean vibration = db.getBooleanSetting(DatabaseHelper.KEY_VIBRATION_ENABLED, true);
            int snooze = db.getIntSetting(DatabaseHelper.KEY_SNOOZE_DURATION, 10);
            String timeFormat = db.getSetting(DatabaseHelper.KEY_TIME_FORMAT, "12");

            AppExecutors.getInstance().postMain(() -> {
                isBinding = true;
                switchNotifications.setChecked(notifications);
                switchSound.setChecked(sound);
                switchVibration.setChecked(vibration);

                int snoozeIndex = 1;
                for (int i = 0; i < SNOOZE_VALUES.length; i++) {
                    if (SNOOZE_VALUES[i] == snooze) {
                        snoozeIndex = i;
                        break;
                    }
                }
                spinnerSnoozeDuration.setSelection(snoozeIndex);

                if ("24".equals(timeFormat)) {
                    rb24Hour.setChecked(true);
                } else {
                    rb12Hour.setChecked(true);
                }
                isBinding = false;
            });
        });
    }

    private void setupListeners() {
        switchNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isBinding) return;
            AppExecutors.getInstance().executeDiskIO(() -> {
                DatabaseHelper.getInstance(this).setSetting(
                        DatabaseHelper.KEY_NOTIFICATIONS_ENABLED, String.valueOf(isChecked));
                AlarmScheduler.rescheduleAllActiveAlarms(this);
            });
        });

        switchSound.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isBinding) return;
            saveSettingAsync(DatabaseHelper.KEY_SOUND_ENABLED, String.valueOf(isChecked));
        });

        switchVibration.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isBinding) return;
            saveSettingAsync(DatabaseHelper.KEY_VIBRATION_ENABLED, String.valueOf(isChecked));
        });

        spinnerSnoozeDuration.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (isBinding) return;
                saveSettingAsync(DatabaseHelper.KEY_SNOOZE_DURATION, String.valueOf(SNOOZE_VALUES[position]));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        rgTimeFormat.setOnCheckedChangeListener((group, checkedId) -> {
            if (isBinding) return;
            String value = (checkedId == R.id.rb24Hour) ? "24" : "12";
            saveSettingAsync(DatabaseHelper.KEY_TIME_FORMAT, value);
        });
    }

    private void saveSettingAsync(String key, String value) {
        AppExecutors.getInstance().executeDiskIO(() ->
                DatabaseHelper.getInstance(this).setSetting(key, value));
    }

    private void confirmClearAll() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.clear_confirm_title)
                .setMessage(R.string.clear_confirm_message)
                .setPositiveButton(R.string.confirm, (dialog, which) -> {
                    AppExecutors.getInstance().executeDiskIO(() -> {
                        DatabaseHelper db = DatabaseHelper.getInstance(this);
                        List<MedicineSchedule> schedules = db.getAllSchedules();
                        AlarmScheduler.cancelMedicineAlarms(this, schedules);
                        db.clearAllRecords();
                        AppExecutors.getInstance().postMain(() ->
                                Toast.makeText(this, "All medicine records cleared", Toast.LENGTH_SHORT).show());
                    });
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
