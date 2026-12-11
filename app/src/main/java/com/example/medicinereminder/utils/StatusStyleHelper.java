package com.example.medicinereminder.utils;

import android.content.Context;
import android.content.res.ColorStateList;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.medicinereminder.R;
import com.example.medicinereminder.model.DoseHistory;

/**
 * Applies consistent healthcare status colors to dose status badges.
 */
public final class StatusStyleHelper {

    private StatusStyleHelper() {
    }

    public static void applyDoseStatusStyle(Context context, TextView badge, String status) {
        int textColorRes;
        int bgColorRes;
        if (DoseHistory.STATUS_TAKEN.equals(status)) {
            textColorRes = R.color.colorStatusTaken;
            bgColorRes = R.color.colorStatusTakenBg;
        } else if (DoseHistory.STATUS_MISSED.equals(status)) {
            textColorRes = R.color.colorStatusMissed;
            bgColorRes = R.color.colorStatusMissedBg;
        } else if (DoseHistory.STATUS_SNOOZED.equals(status)) {
            textColorRes = R.color.colorStatusSnoozed;
            bgColorRes = R.color.colorStatusSnoozedBg;
        } else {
            textColorRes = R.color.colorStatusPending;
            bgColorRes = R.color.colorStatusPendingBg;
        }
        badge.setText(status);
        badge.setTextColor(ContextCompat.getColor(context, textColorRes));
        badge.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, bgColorRes)));
    }
}
