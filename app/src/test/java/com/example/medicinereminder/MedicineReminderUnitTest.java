package com.example.medicinereminder;

import com.example.medicinereminder.model.Medicine;
import com.example.medicinereminder.model.MedicineSchedule;
import com.example.medicinereminder.utils.AlarmScheduler;
import com.example.medicinereminder.utils.DateTimeUtils;

import org.junit.Test;

import java.util.Calendar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for scheduling logic, date/time utilities, and adherence calculation.
 */
public class MedicineReminderUnitTest {

    @Test
    public void formatTimeForDisplay_respects12And24HourFormats() {
        assertEquals("08:30", DateTimeUtils.formatTimeForDisplay("08:30", true));
        assertEquals("08:30 AM", DateTimeUtils.formatTimeForDisplay("08:30", false));
        assertEquals("08:30 PM", DateTimeUtils.formatTimeForDisplay("20:30", false));
    }

    @Test
    public void isDateWithinRange_handlesStartAndEndDates() {
        assertTrue(DateTimeUtils.isDateWithinRange("2026-12-11", "2026-12-01", "2026-12-31"));
        assertTrue(DateTimeUtils.isDateWithinRange("2026-12-11", "2026-12-11", ""));
        assertFalse(DateTimeUtils.isDateWithinRange("2026-11-30", "2026-12-01", "2026-12-31"));
        assertFalse(DateTimeUtils.isDateWithinRange("2027-01-01", "2026-12-01", "2026-12-31"));
    }

    @Test
    public void isDayInRepeatDays_matchesCsvDays() {
        String weekdays = "2,3,4,5,6"; // Mon-Fri
        assertTrue(DateTimeUtils.isDayInRepeatDays(Calendar.MONDAY, weekdays));
        assertFalse(DateTimeUtils.isDayInRepeatDays(Calendar.SUNDAY, weekdays));
    }

    @Test
    public void calculateAdherencePercentage_computesCorrectly() {
        assertEquals(0, DateTimeUtils.calculateAdherencePercentage(0, 0));
        assertEquals(75, DateTimeUtils.calculateAdherencePercentage(3, 4));
        assertEquals(100, DateTimeUtils.calculateAdherencePercentage(5, 5));
    }

    @Test
    public void computeNextTriggerTime_rollsToNextValidDay() {
        Medicine med = new Medicine(1, "Vitamin D", "Tablet", "1 tablet", "Once daily",
                "2026-12-10", "2026-12-20", "After food", "", true);
        MedicineSchedule schedule = new MedicineSchedule(10, 1, "08:00", "1,2,3,4,5,6,7", true);

        Calendar now = Calendar.getInstance();
        now.set(2026, Calendar.DECEMBER, 11, 9, 0, 0);
        now.set(Calendar.MILLISECOND, 0);

        Calendar next = AlarmScheduler.computeNextTriggerTime(med, schedule, now);
        assertNotNull(next);
        assertEquals(12, next.get(Calendar.DAY_OF_MONTH));
        assertEquals(8, next.get(Calendar.HOUR_OF_DAY));
        assertEquals(0, next.get(Calendar.MINUTE));
    }

    @Test
    public void computeNextTriggerTime_returnsNullAfterEndDate() {
        Medicine med = new Medicine(1, "Antibiotic", "Capsule", "500mg", "Once daily",
                "2026-12-01", "2026-12-10", "After food", "", true);
        MedicineSchedule schedule = new MedicineSchedule(10, 1, "08:00", "1,2,3,4,5,6,7", true);

        Calendar now = Calendar.getInstance();
        now.set(2026, Calendar.DECEMBER, 11, 9, 0, 0);

        Calendar next = AlarmScheduler.computeNextTriggerTime(med, schedule, now);
        assertNull(next);
    }
}
