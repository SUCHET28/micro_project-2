package com.example.medicinereminder.utils;

import android.app.Activity;
import android.content.Intent;

import com.example.medicinereminder.HistoryActivity;
import com.example.medicinereminder.MainActivity;
import com.example.medicinereminder.R;
import com.example.medicinereminder.ScheduleActivity;
import com.example.medicinereminder.SettingsActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Configures bottom navigation across top-level screens without duplicating listener logic.
 */
public final class NavigationHelper {

    private NavigationHelper() {
    }

    public static void setupBottomNavigation(Activity activity, BottomNavigationView bottomNav, int selectedItemId) {
        bottomNav.setSelectedItemId(selectedItemId);
        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == selectedItemId) {
                return true;
            }
            Intent intent = null;
            if (itemId == R.id.nav_dashboard) {
                intent = new Intent(activity, MainActivity.class);
            } else if (itemId == R.id.nav_schedule) {
                intent = new Intent(activity, ScheduleActivity.class);
            } else if (itemId == R.id.nav_history) {
                intent = new Intent(activity, HistoryActivity.class);
            } else if (itemId == R.id.nav_settings) {
                intent = new Intent(activity, SettingsActivity.class);
            }
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                activity.startActivity(intent);
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    activity.overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN, 0, 0);
                }
                if (!(activity instanceof MainActivity)) {
                    activity.finish();
                }
                return true;
            }
            return false;
        });
    }
}
