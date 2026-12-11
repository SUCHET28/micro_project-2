package com.example.medicinereminder;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.medicinereminder.adapter.HistoryAdapter;
import com.example.medicinereminder.database.DatabaseHelper;
import com.example.medicinereminder.model.DoseHistory;
import com.example.medicinereminder.model.Medicine;
import com.example.medicinereminder.utils.AppExecutors;
import com.example.medicinereminder.utils.DateTimeUtils;
import com.example.medicinereminder.utils.NavigationHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Displays chronological dose history with medicine-name and date filters.
 */
public class HistoryActivity extends AppCompatActivity implements HistoryAdapter.HistoryClickListener {

    private Spinner spinnerFilterMedicine;
    private MaterialButton btnFilterDate;
    private TextView tvHistorySummary;
    private TextView tvEmptyHistory;
    private HistoryAdapter adapter;

    private final List<Medicine> medicineList = new ArrayList<>();
    private long selectedMedicineId = -1;
    private String selectedDate = "";
    private boolean spinnerInitialized = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        spinnerFilterMedicine = findViewById(R.id.spinnerFilterMedicine);
        btnFilterDate = findViewById(R.id.btnFilterDate);
        tvHistorySummary = findViewById(R.id.tvHistorySummary);
        tvEmptyHistory = findViewById(R.id.tvEmptyHistory);

        RecyclerView recycler = findViewById(R.id.recyclerHistory);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new HistoryAdapter(this);
        recycler.setAdapter(adapter);

        btnFilterDate.setOnClickListener(v -> showDateFilterDialog());

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);
        NavigationHelper.setupBottomNavigation(this, bottomNav, R.id.nav_history);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadFilterOptionsAndHistory();
    }

    private void loadFilterOptionsAndHistory() {
        AppExecutors.getInstance().executeDiskIO(() -> {
            DatabaseHelper db = DatabaseHelper.getInstance(this);
            List<Medicine> meds = db.getAllMedicines();

            AppExecutors.getInstance().postMain(() -> {
                medicineList.clear();
                medicineList.addAll(meds);

                List<String> labels = new ArrayList<>();
                labels.add(getString(R.string.filter_all_medicines));
                int selectedIndex = 0;
                for (int i = 0; i < medicineList.size(); i++) {
                    Medicine m = medicineList.get(i);
                    labels.add(m.getMedicineName());
                    if (m.getMedicineId() == selectedMedicineId) {
                        selectedIndex = i + 1;
                    }
                }

                spinnerInitialized = false;
                spinnerFilterMedicine.setAdapter(new ArrayAdapter<>(
                        this, android.R.layout.simple_spinner_dropdown_item, labels));
                spinnerFilterMedicine.setSelection(selectedIndex);
                spinnerFilterMedicine.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                        if (!spinnerInitialized) {
                            spinnerInitialized = true;
                            return;
                        }
                        selectedMedicineId = (position == 0) ? -1 : medicineList.get(position - 1).getMedicineId();
                        loadHistory();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                });

                loadHistory();
            });
        });
    }

    private void showDateFilterDialog() {
        Calendar cal = Calendar.getInstance();
        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    selectedDate = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                    btnFilterDate.setText(selectedDate);
                    loadHistory();
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        );
        dialog.setButton(DatePickerDialog.BUTTON_NEUTRAL, getString(R.string.filter_clear_date), (d, w) -> {
            selectedDate = "";
            btnFilterDate.setText(R.string.filter_pick_date);
            loadHistory();
        });
        dialog.show();
    }

    private void loadHistory() {
        AppExecutors.getInstance().executeDiskIO(() -> {
            DatabaseHelper db = DatabaseHelper.getInstance(this);
            List<DoseHistory> history = db.getDoseHistoryFiltered(selectedMedicineId, selectedDate);
            boolean is24Hour = "24".equals(db.getSetting(DatabaseHelper.KEY_TIME_FORMAT, "12"));

            int taken = 0;
            int missed = 0;
            for (DoseHistory d : history) {
                if (DoseHistory.STATUS_TAKEN.equals(d.getStatus())) {
                    taken++;
                } else if (DoseHistory.STATUS_MISSED.equals(d.getStatus())) {
                    missed++;
                }
            }
            int adherence = DateTimeUtils.calculateAdherencePercentage(taken, history.size());
            String summary = "Total: " + history.size() + "  •  Taken: " + taken
                    + "  •  Missed: " + missed + "  •  Adherence: " + adherence + "%";

            AppExecutors.getInstance().postMain(() -> {
                tvHistorySummary.setText(summary);
                adapter.submitList(history, is24Hour);
                tvEmptyHistory.setVisibility(history.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }

    @Override
    public void onHistoryItemClick(DoseHistory item) {
        if (DoseHistory.STATUS_TAKEN.equals(item.getStatus())) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Mark Dose as Taken?")
                .setMessage("Mark " + item.getMedicineName() + " (" + item.getScheduledDatetime() + ") as Taken?")
                .setPositiveButton(R.string.mark_taken, (dialog, which) -> {
                    AppExecutors.getInstance().executeDiskIO(() -> {
                        DatabaseHelper.getInstance(this).updateDoseStatus(
                                item.getDoseId(),
                                DoseHistory.STATUS_TAKEN,
                                DateTimeUtils.getCurrentDateTimeString()
                        );
                        AppExecutors.getInstance().postMain(() -> {
                            Toast.makeText(this, "Dose marked as taken", Toast.LENGTH_SHORT).show();
                            loadHistory();
                        });
                    });
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
