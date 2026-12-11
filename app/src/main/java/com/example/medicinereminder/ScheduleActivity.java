package com.example.medicinereminder;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.medicinereminder.adapter.ScheduleAdapter;
import com.example.medicinereminder.database.DatabaseHelper;
import com.example.medicinereminder.model.Medicine;
import com.example.medicinereminder.model.MedicineSchedule;
import com.example.medicinereminder.utils.AlarmScheduler;
import com.example.medicinereminder.utils.AppExecutors;
import com.example.medicinereminder.utils.DateTimeUtils;
import com.example.medicinereminder.utils.NavigationHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Displays daily and weekly medicine schedules with options to edit, pause/resume, or delete.
 */
public class ScheduleActivity extends AppCompatActivity implements ScheduleAdapter.ScheduleActionListener {

    private ScheduleAdapter adapter;
    private TextView tvEmptySchedule;
    private boolean showWeekly = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_schedule);

        tvEmptySchedule = findViewById(R.id.tvEmptySchedule);
        RecyclerView recycler = findViewById(R.id.recyclerSchedule);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ScheduleAdapter(this);
        recycler.setAdapter(adapter);

        TabLayout tabLayout = findViewById(R.id.tabLayoutSchedule);
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                showWeekly = (tab.getPosition() == 1);
                loadSchedules();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });

        FloatingActionButton fab = findViewById(R.id.fabAddMedicine);
        fab.setOnClickListener(v -> startActivity(new Intent(this, AddMedicineActivity.class)));

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);
        NavigationHelper.setupBottomNavigation(this, bottomNav, R.id.nav_schedule);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSchedules();
    }

    private void loadSchedules() {
        AppExecutors.getInstance().executeDiskIO(() -> {
            DatabaseHelper db = DatabaseHelper.getInstance(this);
            List<Medicine> medicines = db.getAllMedicines();
            boolean is24Hour = "24".equals(db.getSetting(DatabaseHelper.KEY_TIME_FORMAT, "12"));

            String today = DateTimeUtils.getTodayDateString();
            int todayDay = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);

            List<ScheduleAdapter.ScheduleRow> rows = new ArrayList<>();
            for (Medicine med : medicines) {
                List<MedicineSchedule> schedules = db.getSchedulesForMedicine(med.getMedicineId());
                if (!showWeekly) {
                    if (!med.isActive() || !DateTimeUtils.isDateWithinRange(today, med.getStartDate(), med.getEndDate())) {
                        continue;
                    }
                    boolean hasToday = false;
                    for (MedicineSchedule s : schedules) {
                        if (s.isEnabled() && DateTimeUtils.isDayInRepeatDays(todayDay, s.getRepeatDays())) {
                            hasToday = true;
                            break;
                        }
                    }
                    if (!hasToday) {
                        continue;
                    }
                }
                rows.add(new ScheduleAdapter.ScheduleRow(med, schedules));
            }

            AppExecutors.getInstance().postMain(() -> {
                adapter.submitList(rows, is24Hour);
                tvEmptySchedule.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }

    @Override
    public void onTogglePause(ScheduleAdapter.ScheduleRow row) {
        boolean nextActive = !row.medicine.isActive();
        AppExecutors.getInstance().executeDiskIO(() -> {
            DatabaseHelper db = DatabaseHelper.getInstance(this);
            db.setMedicineActive(row.medicine.getMedicineId(), nextActive);
            row.medicine.setActive(nextActive);
            if (nextActive) {
                AlarmScheduler.scheduleMedicineAlarms(this, row.medicine, row.schedules);
            } else {
                AlarmScheduler.cancelMedicineAlarms(this, row.schedules);
            }
            AppExecutors.getInstance().postMain(() -> {
                Toast.makeText(this, nextActive ? "Medicine resumed" : "Medicine paused", Toast.LENGTH_SHORT).show();
                loadSchedules();
            });
        });
    }

    @Override
    public void onEdit(ScheduleAdapter.ScheduleRow row) {
        Intent intent = new Intent(this, AddMedicineActivity.class);
        intent.putExtra(AddMedicineActivity.EXTRA_MEDICINE_ID, row.medicine.getMedicineId());
        startActivity(intent);
    }

    @Override
    public void onDelete(ScheduleAdapter.ScheduleRow row) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_confirm_title)
                .setMessage(R.string.delete_confirm_message)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    AppExecutors.getInstance().executeDiskIO(() -> {
                        DatabaseHelper db = DatabaseHelper.getInstance(this);
                        AlarmScheduler.cancelMedicineAlarms(this, row.schedules);
                        db.deleteMedicine(row.medicine.getMedicineId());
                        AppExecutors.getInstance().postMain(() -> {
                            Toast.makeText(this, "Medicine deleted", Toast.LENGTH_SHORT).show();
                            loadSchedules();
                        });
                    });
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    public void onItemClick(ScheduleAdapter.ScheduleRow row) {
        Intent intent = new Intent(this, MedicineDetailsActivity.class);
        intent.putExtra(MedicineDetailsActivity.EXTRA_MEDICINE_ID, row.medicine.getMedicineId());
        startActivity(intent);
    }
}
