package com.example.medicinereminder.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.medicinereminder.R;
import com.example.medicinereminder.model.DoseHistory;
import com.example.medicinereminder.utils.DateTimeUtils;
import com.example.medicinereminder.utils.StatusStyleHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for chronological dose history records.
 */
public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {

    public interface HistoryClickListener {
        void onHistoryItemClick(DoseHistory item);
    }

    private final List<DoseHistory> items = new ArrayList<>();
    private final HistoryClickListener listener;
    private boolean is24HourFormat = false;

    public HistoryAdapter(HistoryClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<DoseHistory> newItems, boolean is24HourFormat) {
        this.items.clear();
        if (newItems != null) {
            this.items.addAll(newItems);
        }
        this.is24HourFormat = is24HourFormat;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_dose_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DoseHistory item = items.get(position);
        String title = item.getMedicineName() + " (" + item.getDosage() + ")";
        holder.tvHistoryMedName.setText(title);

        String scheduledDisplay = DateTimeUtils.formatDateTimeForDisplay(item.getScheduledDatetime(), is24HourFormat);
        holder.tvHistoryScheduledTime.setText("Scheduled: " + scheduledDisplay);

        if (DoseHistory.STATUS_TAKEN.equals(item.getStatus())
                && item.getActualTakenDatetime() != null
                && !item.getActualTakenDatetime().isEmpty()) {
            holder.tvHistoryActualTime.setVisibility(View.VISIBLE);
            String actualDisplay = DateTimeUtils.formatDateTimeForDisplay(item.getActualTakenDatetime(), is24HourFormat);
            holder.tvHistoryActualTime.setText("Taken at: " + actualDisplay);
        } else {
            holder.tvHistoryActualTime.setVisibility(View.GONE);
        }

        StatusStyleHelper.applyDoseStatusStyle(holder.itemView.getContext(), holder.tvHistoryStatus, item.getStatus());
        holder.itemView.setOnClickListener(v -> listener.onHistoryItemClick(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvHistoryMedName;
        final TextView tvHistoryScheduledTime;
        final TextView tvHistoryActualTime;
        final TextView tvHistoryStatus;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvHistoryMedName = itemView.findViewById(R.id.tvHistoryMedName);
            tvHistoryScheduledTime = itemView.findViewById(R.id.tvHistoryScheduledTime);
            tvHistoryActualTime = itemView.findViewById(R.id.tvHistoryActualTime);
            tvHistoryStatus = itemView.findViewById(R.id.tvHistoryStatus);
        }
    }
}
