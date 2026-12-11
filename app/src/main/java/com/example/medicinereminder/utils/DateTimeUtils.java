package com.example.medicinereminder.utils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Utility methods for date/time formatting, schedule matching, and adherence calculation.
 */
public final class DateTimeUtils {
    public static final String DATE_FORMAT = "yyyy-MM-dd";
    public static final String TIME_24_FORMAT = "HH:mm";
    public static final String TIME_12_FORMAT = "hh:mm a";
    public static final String DATETIME_24_FORMAT = "yyyy-MM-dd HH:mm";
    public static final String DATETIME_12_FORMAT = "yyyy-MM-dd hh:mm a";

    private DateTimeUtils() {
    }

    public static String getTodayDateString() {
        return new SimpleDateFormat(DATE_FORMAT, Locale.US).format(new Date());
    }

    public static String getCurrentDateTimeString() {
        return new SimpleDateFormat(DATETIME_24_FORMAT, Locale.US).format(new Date());
    }

    public static String formatDisplayHeaderDate(Date date) {
        return new SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault()).format(date);
    }

    public static String formatTimeForDisplay(String hhMm, boolean is24Hour) {
        if (hhMm == null || hhMm.trim().isEmpty()) {
            return "";
        }
        if (is24Hour) {
            return hhMm;
        }
        try {
            SimpleDateFormat inFmt = new SimpleDateFormat(TIME_24_FORMAT, Locale.US);
            SimpleDateFormat outFmt = new SimpleDateFormat(TIME_12_FORMAT, Locale.US);
            Date parsed = inFmt.parse(hhMm);
            return parsed != null ? outFmt.format(parsed) : hhMm;
        } catch (ParseException e) {
            return hhMm;
        }
    }

    public static String formatDateTimeForDisplay(String yyyyMmDdHhMm, boolean is24Hour) {
        if (yyyyMmDdHhMm == null || yyyyMmDdHhMm.trim().isEmpty()) {
            return "";
        }
        if (is24Hour) {
            return yyyyMmDdHhMm;
        }
        try {
            SimpleDateFormat inFmt = new SimpleDateFormat(DATETIME_24_FORMAT, Locale.US);
            SimpleDateFormat outFmt = new SimpleDateFormat(DATETIME_12_FORMAT, Locale.US);
            Date parsed = inFmt.parse(yyyyMmDdHhMm);
            return parsed != null ? outFmt.format(parsed) : yyyyMmDdHhMm;
        } catch (ParseException e) {
            return yyyyMmDdHhMm;
        }
    }

    public static boolean isDateWithinRange(String targetDate, String startDate, String endDate) {
        if (targetDate == null || startDate == null || startDate.isEmpty()) {
            return false;
        }
        if (targetDate.compareTo(startDate) < 0) {
            return false;
        }
        if (endDate != null && !endDate.trim().isEmpty() && targetDate.compareTo(endDate) > 0) {
            return false;
        }
        return true;
    }

    public static boolean isDayInRepeatDays(int calendarDayOfWeek, String repeatDaysCsv) {
        if (repeatDaysCsv == null || repeatDaysCsv.trim().isEmpty()) {
            return true;
        }
        String target = String.valueOf(calendarDayOfWeek);
        String[] parts = repeatDaysCsv.split(",");
        for (String part : parts) {
            if (target.equals(part.trim())) {
                return true;
            }
        }
        return false;
    }

    public static String formatRepeatDaysSummary(String repeatDaysCsv) {
        if (repeatDaysCsv == null || repeatDaysCsv.trim().isEmpty()) {
            return "Every day";
        }
        String[] dayNames = {"", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
        List<String> selected = new ArrayList<>();
        for (int day = Calendar.SUNDAY; day <= Calendar.SATURDAY; day++) {
            if (isDayInRepeatDays(day, repeatDaysCsv)) {
                selected.add(dayNames[day]);
            }
        }
        if (selected.size() == 7) {
            return "Every day";
        }
        if (selected.isEmpty()) {
            return "No days selected";
        }
        return String.join(", ", selected);
    }

    public static int calculateAdherencePercentage(int takenCount, int totalCount) {
        if (totalCount <= 0) {
            return 0;
        }
        int clampedTaken = Math.max(0, Math.min(takenCount, totalCount));
        return Math.round((clampedTaken * 100.0f) / totalCount);
    }

    public static String subtractMinutesFromDateTime(String yyyyMmDdHhMm, int minutes) {
        try {
            SimpleDateFormat fmt = new SimpleDateFormat(DATETIME_24_FORMAT, Locale.US);
            Date d = fmt.parse(yyyyMmDdHhMm);
            if (d == null) {
                return yyyyMmDdHhMm;
            }
            Calendar cal = Calendar.getInstance();
            cal.setTime(d);
            cal.add(Calendar.MINUTE, -minutes);
            return fmt.format(cal.getTime());
        } catch (ParseException e) {
            return yyyyMmDdHhMm;
        }
    }
}
