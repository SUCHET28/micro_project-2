package com.example.medicinereminder.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.medicinereminder.R;
import com.example.medicinereminder.model.DoseHistory;
import com.example.medicinereminder.model.TodayDoseItem;
import com.example.medicinereminder.utils.DateTimeUtils;
import com.example.medicinereminder.utils.StatusStyleHelper;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for today's scheduled doses on the Dashboard.
 */
public class TodayDoseAdapter extends RecyclerView.Adapter<TodayDoseAdapter.ViewHolder> {

    public interface DoseActionListener {
        void onMarkTaken(TodayDoseItem item);
        void onSnooze(TodayDoseItem item);
        void onItemClick(TodayDoseItem item);
    }

    private final List<TodayDoseItem> items = new ArrayList<>();
    private final DoseActionListener listener;
    private boolean is24HourFormat = false;

    public TodayDoseAdapter(DoseActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<TodayDoseItem> newItems, boolean is24HourFormat) {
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
                .inflate(R.layout.item_dashboard_dose, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        TodayDoseItem item = items.get(position);
        holder.tvDoseTime.setText(DateTimeUtils.formatTimeForDisplay(item.getReminderTime(), is24HourFormat));
        holder.tvDoseMedicineName.setText(item.getMedicineName());

        String info = item.getDosage();
        if (item.getInstructions() != null && !item.getInstructions().isEmpty()) {
            info += " • " + item.getInstructions();
        }
        holder.tvDoseInfo.setText(info);

        StatusStyleHelper.applyDoseStatusStyle(holder.itemView.getContext(), holder.tvDoseStatusBadge, item.getStatus());

        boolean canAct = DoseHistory.STATUS_PENDING.equals(item.getStatus())
                || DoseHistory.STATUS_SNOOZED.equals(item.getStatus());
        holder.layoutDoseActions.setVisibility(canAct ? View.VISIBLE : View.GONE);

        holder.btnTakeDose.setOnClickListener(v -> listener.onMarkTaken(item));
        holder.btnSnoozeDose.setOnClickListener(v -> listener.onSnooze(item));
        holder.itemView.setOnClickListener(v -> listener.onItemClick(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvDoseTime;
        final TextView tvDoseMedicineName;
        final TextView tvDoseInfo;
        final TextView tvDoseStatusBadge;
        final LinearLayout layoutDoseActions;
        final MaterialButton btnSnoozeDose;
        final MaterialButton btnTakeDose;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDoseTime = itemView.findViewById(R.id.tvDoseTime);
            tvDoseMedicineName = itemView.findViewById(R.id.tvDoseMedicineName);
            tvDoseInfo = itemView.findViewById(R.id.tvDoseInfo);
            tvDoseStatusBadge = itemView.findViewById(R.id.tvDoseStatusBadge);
            layoutDoseActions = itemView.findViewById(R.id.layoutDoseActions);
            btnSnoozeDose = itemView.findViewById(R.id.btnSnoozeDose);
            btnTakeDose = itemView.findViewById(R.id.btnTakeDose);
        }
    }
}
