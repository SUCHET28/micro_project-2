package com.example.medicinereminder;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.medicinereminder.adapter.TodayDoseAdapter;
import com.example.medicinereminder.database.DatabaseHelper;
import com.example.medicinereminder.model.DoseHistory;
import com.example.medicinereminder.model.TodayDoseItem;
import com.example.medicinereminder.utils.AlarmScheduler;
import com.example.medicinereminder.utils.AppExecutors;
import com.example.medicinereminder.utils.DateTimeUtils;
import com.example.medicinereminder.utils.NavigationHelper;
import com.example.medicinereminder.utils.NotificationHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.Date;
import java.util.List;

/**
 * Dashboard screen displaying today's adherence, active medicine count,
 * scheduled doses, and quick access to Add Medicine.
 */
public class MainActivity extends AppCompatActivity implements TodayDoseAdapter.DoseActionListener {

    private TextView tvTodayDate;
    private TextView tvAdherencePercent;
    private TextView tvActiveCount;
    private TextView tvTakenCount;
    private TextView tvPendingCount;
    private TextView tvMissedCount;
    private TextView tvEmptyDashboard;
    private MaterialCardView cardPermissionBanner;
    private TextView tvPermissionMessage;
    private MaterialButton btnEnablePermission;
    private TodayDoseAdapter adapter;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                updatePermissionBanner();
                if (!granted) {
                    Toast.makeText(this, "Notification permission is required for reminders.", Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvTodayDate = findViewById(R.id.tvTodayDate);
        tvAdherencePercent = findViewById(R.id.tvAdherencePercent);
        tvActiveCount = findViewById(R.id.tvActiveCount);
        tvTakenCount = findViewById(R.id.tvTakenCount);
        tvPendingCount = findViewById(R.id.tvPendingCount);
        tvMissedCount = findViewById(R.id.tvMissedCount);
        tvEmptyDashboard = findViewById(R.id.tvEmptyDashboard);
        cardPermissionBanner = findViewById(R.id.cardPermissionBanner);
        tvPermissionMessage = findViewById(R.id.tvPermissionMessage);
        btnEnablePermission = findViewById(R.id.btnEnablePermission);

        RecyclerView recycler = findViewById(R.id.recyclerDashboardDoses);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TodayDoseAdapter(this);
        recycler.setAdapter(adapter);

        FloatingActionButton fab = findViewById(R.id.fabAddMedicine);
        fab.setOnClickListener(v -> startActivity(new Intent(this, AddMedicineActivity.class)));

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);
        NavigationHelper.setupBottomNavigation(this, bottomNav, R.id.nav_dashboard);

        requestNotificationPermissionIfNeeded();
    }

    @Override
    protected void onResume() {
        super.onResume();
        tvTodayDate.setText(DateTimeUtils.formatDisplayHeaderDate(new Date()));
        updatePermissionBanner();
        loadDashboardData();
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && !NotificationHelper.hasNotificationPermission(this)) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private void updatePermissionBanner() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && !NotificationHelper.hasNotificationPermission(this)) {
            cardPermissionBanner.setVisibility(View.VISIBLE);
            tvPermissionMessage.setText(R.string.permission_banner_notification);
            btnEnablePermission.setOnClickListener(v ->
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS));
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && !AlarmScheduler.canScheduleExactAlarms(this)) {
            cardPermissionBanner.setVisibility(View.VISIBLE);
            tvPermissionMessage.setText(R.string.permission_banner_exact_alarm);
            btnEnablePermission.setOnClickListener(v -> {
                Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            });
        } else {
            cardPermissionBanner.setVisibility(View.GONE);
        }
    }

    private void loadDashboardData() {
        AppExecutors.getInstance().executeDiskIO(() -> {
            DatabaseHelper db = DatabaseHelper.getInstance(this);
            int activeCount = db.getActiveMedicineCount();
            List<TodayDoseItem> todayDoses = db.getTodayDoses();
            boolean is24Hour = "24".equals(db.getSetting(DatabaseHelper.KEY_TIME_FORMAT, "12"));

            int taken = 0;
            int pending = 0;
            int missed = 0;
            for (TodayDoseItem item : todayDoses) {
                String status = item.getStatus();
                if (DoseHistory.STATUS_TAKEN.equals(status)) {
                    taken++;
                } else if (DoseHistory.STATUS_MISSED.equals(status)) {
                    missed++;
                } else {
                    pending++;
                }
            }
            int adherence = DateTimeUtils.calculateAdherencePercentage(taken, todayDoses.size());

            int finalTaken = taken;
            int finalPending = pending;
            int finalMissed = missed;
            AppExecutors.getInstance().postMain(() -> {
                tvActiveCount.setText(String.valueOf(activeCount));
                tvTakenCount.setText(String.valueOf(finalTaken));
                tvPendingCount.setText(String.valueOf(finalPending));
                tvMissedCount.setText(String.valueOf(finalMissed));
                tvAdherencePercent.setText(adherence + "%");

                adapter.submitList(todayDoses, is24Hour);
                tvEmptyDashboard.setVisibility(todayDoses.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }

    @Override
    public void onMarkTaken(TodayDoseItem item) {
        AppExecutors.getInstance().executeDiskIO(() -> {
            DatabaseHelper db = DatabaseHelper.getInstance(this);
            db.updateDoseStatus(item.getDoseId(), DoseHistory.STATUS_TAKEN,
                    DateTimeUtils.getCurrentDateTimeString());
            int notifId = NotificationHelper.buildNotificationId(item.getMedicineId(), item.getScheduledDatetime());
            NotificationHelper.cancelNotification(this, notifId);
            AppExecutors.getInstance().postMain(() -> {
                Toast.makeText(this, item.getMedicineName() + " marked as taken", Toast.LENGTH_SHORT).show();
                loadDashboardData();
            });
        });
    }

    @Override
    public void onSnooze(TodayDoseItem item) {
        AppExecutors.getInstance().executeDiskIO(() -> {
            DatabaseHelper db = DatabaseHelper.getInstance(this);
            db.updateDoseStatus(item.getDoseId(), DoseHistory.STATUS_SNOOZED, "");
            int snoozeMinutes = db.getIntSetting(DatabaseHelper.KEY_SNOOZE_DURATION, 10);
            AlarmScheduler.scheduleSnoozeAlarm(
                    this,
                    item.getMedicineId(),
                    item.getScheduleId(),
                    item.getMedicineName(),
                    item.getDosage(),
                    item.getReminderTime(),
                    item.getScheduledDatetime(),
                    snoozeMinutes
            );
            int notifId = NotificationHelper.buildNotificationId(item.getMedicineId(), item.getScheduledDatetime());
            NotificationHelper.cancelNotification(this, notifId);
            AppExecutors.getInstance().postMain(() -> {
                Toast.makeText(this, "Snoozed for " + snoozeMinutes + " minutes", Toast.LENGTH_SHORT).show();
                loadDashboardData();
            });
        });
    }

    @Override
    public void onItemClick(TodayDoseItem item) {
        Intent intent = new Intent(this, MedicineDetailsActivity.class);
        intent.putExtra(MedicineDetailsActivity.EXTRA_MEDICINE_ID, item.getMedicineId());
        startActivity(intent);
    }
}
