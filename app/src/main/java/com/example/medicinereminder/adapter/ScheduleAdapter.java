package com.example.medicinereminder.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.medicinereminder.R;
import com.example.medicinereminder.model.Medicine;
import com.example.medicinereminder.model.MedicineSchedule;
import com.example.medicinereminder.utils.DateTimeUtils;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for displaying medicines and their schedules in ScheduleActivity.
 */
public class ScheduleAdapter extends RecyclerView.Adapter<ScheduleAdapter.ViewHolder> {

    public static class ScheduleRow {
        public final Medicine medicine;
        public final List<MedicineSchedule> schedules;

        public ScheduleRow(Medicine medicine, List<MedicineSchedule> schedules) {
            this.medicine = medicine;
            this.schedules = schedules;
        }
    }

    public interface ScheduleActionListener {
        void onTogglePause(ScheduleRow row);
        void onEdit(ScheduleRow row);
        void onDelete(ScheduleRow row);
        void onItemClick(ScheduleRow row);
    }

    private final List<ScheduleRow> rows = new ArrayList<>();
    private final ScheduleActionListener listener;
    private boolean is24HourFormat = false;

    public ScheduleAdapter(ScheduleActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<ScheduleRow> newRows, boolean is24HourFormat) {
        this.rows.clear();
        if (newRows != null) {
            this.rows.addAll(newRows);
        }
        this.is24HourFormat = is24HourFormat;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_schedule_medicine, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ScheduleRow row = rows.get(position);
        Medicine med = row.medicine;
        Context ctx = holder.itemView.getContext();

        holder.tvScheduleMedName.setText(med.getMedicineName());
        holder.tvScheduleDosage.setText(med.getMedicineType() + " • " + med.getDosage());

        if (med.isActive()) {
            holder.tvScheduleState.setText("Active");
            holder.tvScheduleState.setTextColor(ContextCompat.getColor(ctx, R.color.colorStatusTaken));
            holder.tvScheduleState.setBackgroundTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.colorStatusTakenBg)));
            holder.btnSchedulePause.setText(R.string.pause);
        } else {
            holder.tvScheduleState.setText("Paused");
            holder.tvScheduleState.setTextColor(ContextCompat.getColor(ctx, R.color.colorPaused));
            holder.tvScheduleState.setBackgroundTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.colorPausedBg)));
            holder.btnSchedulePause.setText(R.string.resume);
        }

        List<String> formattedTimes = new ArrayList<>();
        String repeatDaysSummary = "Every day";
        for (MedicineSchedule s : row.schedules) {
            formattedTimes.add(DateTimeUtils.formatTimeForDisplay(s.getReminderTime(), is24HourFormat));
            repeatDaysSummary = DateTimeUtils.formatRepeatDaysSummary(s.getRepeatDays());
        }
        holder.tvScheduleTimes.setText("Times: " + (formattedTimes.isEmpty() ? "None" : String.join(", ", formattedTimes)));
        holder.tvScheduleDays.setText("Days: " + repeatDaysSummary);

        holder.btnSchedulePause.setOnClickListener(v -> listener.onTogglePause(row));
        holder.btnScheduleEdit.setOnClickListener(v -> listener.onEdit(row));
        holder.btnScheduleDelete.setOnClickListener(v -> listener.onDelete(row));
        holder.itemView.setOnClickListener(v -> listener.onItemClick(row));
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvScheduleMedName;
        final TextView tvScheduleDosage;
        final TextView tvScheduleState;
        final TextView tvScheduleTimes;
        final TextView tvScheduleDays;
        final MaterialButton btnSchedulePause;
        final MaterialButton btnScheduleEdit;
        final MaterialButton btnScheduleDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvScheduleMedName = itemView.findViewById(R.id.tvScheduleMedName);
            tvScheduleDosage = itemView.findViewById(R.id.tvScheduleDosage);
            tvScheduleState = itemView.findViewById(R.id.tvScheduleState);
            tvScheduleTimes = itemView.findViewById(R.id.tvScheduleTimes);
            tvScheduleDays = itemView.findViewById(R.id.tvScheduleDays);
            btnSchedulePause = itemView.findViewById(R.id.btnSchedulePause);
            btnScheduleEdit = itemView.findViewById(R.id.btnScheduleEdit);
            btnScheduleDelete = itemView.findViewById(R.id.btnScheduleDelete);
        }
    }
}
