# Medicine Reminder (Android - Java & XML)

## Project Overview
**Medicine Reminder** is a native Android application built with Java, XML layouts, Material Design 3, and SQLite (`SQLiteOpenHelper`). It helps users add medicines, schedule recurring reminders, receive local notifications with quick actions, track daily dose adherence, and review medication history.

## Features
- **Dashboard**: Shows today's adherence percentage, active medicine count, Taken/Pending/Missed dose counts, today's scheduled doses with quick **Taken** / **Snooze** actions, and permission status banners.
- **Add / Edit Medicine**: Supports medicine name, type (Tablet, Capsule, Syrup, Injection, Drops, Other), dosage, frequency (Once daily, Twice daily, Three times daily, Custom), start/end dates, multiple reminder times, repeat days, food instructions, and optional notes.
- **Notifications & Alarms**:
  - Uses `AlarmManager` (`setExactAndAllowWhileIdle` when permitted, with `setAndAllowWhileIdle` fallback on Android 12+ if exact alarms are not granted).
  - Uses Android 8+ Notification Channels (`NotificationChannel`) supporting sound and vibration preferences.
  - Handles Android 13+ `POST_NOTIFICATIONS` runtime permission.
  - Provides **Mark as Taken**, **Snooze**, and **Dismiss** notification actions (dismissing never marks a dose as taken).
  - Reschedules active alarms on `BOOT_COMPLETED`, time/timezone changes, and exact-alarm permission changes via `BootReceiver`.
- **Medicine Schedule**: Daily and Weekly schedule views with Pause/Resume, Edit, and Delete (with confirmation dialog).
- **Dose Tracking & History**: Tracks `Pending`, `Taken`, `Missed`, and `Snoozed` statuses, calculates daily/filtered adherence percentage, and filters history by medicine name and date.
- **Settings**: Toggle notifications, sound, vibration, default snooze duration (5/10/15/30 min), 12-hour vs 24-hour time format, and clear all records with confirmation.

## Technologies Used
- **Language**: Java 17 (Android Gradle Plugin 9.2.1, Gradle 9.8.1)
- **UI**: Android XML + Material Components (`com.google.android.material:material:1.12.0`)
- **Database**: SQLite via `SQLiteOpenHelper`
- **Background & Alerts**: `AlarmManager`, `BroadcastReceiver`, `NotificationManager`
- **Minimum SDK**: API 26 (Android 8.0) | **Target SDK**: API 36

## Folder Structure
```text
d:\micro_project 2\
├── app/
│   ├── build.gradle
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/medicinereminder/
│       │   │   ├── MainActivity.java
│       │   │   ├── AddMedicineActivity.java
│       │   │   ├── MedicineDetailsActivity.java
│       │   │   ├── ScheduleActivity.java
│       │   │   ├── HistoryActivity.java
│       │   │   ├── SettingsActivity.java
│       │   │   ├── adapter/
│       │   │   │   ├── TodayDoseAdapter.java
│       │   │   │   ├── ScheduleAdapter.java
│       │   │   │   └── HistoryAdapter.java
│       │   │   ├── database/
│       │   │   │   └── DatabaseHelper.java
│       │   │   ├── model/
│       │   │   │   ├── Medicine.java
│       │   │   │   ├── MedicineSchedule.java
│       │   │   │   ├── DoseHistory.java
│       │   │   │   └── TodayDoseItem.java
│       │   │   ├── receiver/
│       │   │   │   ├── ReminderReceiver.java
│       │   │   │   ├── DoseActionReceiver.java
│       │   │   │   └── BootReceiver.java
│       │   │   └── utils/
│       │   │       ├── AlarmScheduler.java
│       │   │       ├── NotificationHelper.java
│       │   │       ├── DateTimeUtils.java
│       │   │       ├── AppExecutors.java
│       │   │       ├── NavigationHelper.java
│       │   │       └── StatusStyleHelper.java
│       │   └── res/
│       │       ├── drawable/
│       │       ├── layout/
│       │       ├── menu/
│       │       ├── mipmap-anydpi-v26/
│       │       └── values/
│       └── test/java/com/example/medicinereminder/
│           └── MedicineReminderUnitTest.java
├── build.gradle
├── settings.gradle
└── README.md
```

## Installation & How to Run
1. Open `d:\micro_project 2` in VS Code or Android Studio.
2. Ensure `local.properties` points to your Android SDK (`sdk.dir`).
3. Build the debug APK and run unit tests:
   ```powershell
   .\gradlew.bat testDebugUnitTest assembleDebug
   ```
4. Install on an Android emulator or device (API 26+):
   ```powershell
   .\gradlew.bat installDebug
   ```

## Database Schema
- **Medicines**: `medicine_id` (PK), `medicine_name`, `medicine_type`, `dosage`, `frequency`, `start_date`, `end_date`, `instructions`, `notes`, `is_active`
- **MedicineSchedules**: `schedule_id` (PK), `medicine_id` (FK -> `Medicines` ON DELETE CASCADE), `reminder_time` (`HH:mm`), `repeat_days`, `is_enabled`
- **DoseHistory**: `dose_id` (PK), `medicine_id` (FK -> `Medicines` ON DELETE CASCADE), `scheduled_datetime`, `actual_taken_datetime`, `status`, `UNIQUE(medicine_id, scheduled_datetime)`
- **Settings**: `setting_id` (PK), `setting_name` (UNIQUE), `setting_value`

## Notification Architecture
1. `AlarmScheduler` computes the next valid trigger timestamp per `MedicineSchedule` using unique `PendingIntent` request codes (`scheduleId` for regular reminders, `100000 + scheduleId` for snooze).
2. `ReminderReceiver` uses `goAsync()` + `AppExecutors` to verify the medicine/schedule is active and not already `Taken`, displays the notification via `NotificationHelper`, and schedules the next occurrence.
3. `DoseActionReceiver` handles `ACTION_MARK_TAKEN`, `ACTION_SNOOZE`, and `ACTION_DISMISS`. Dismissing only cancels the notification without marking the dose as taken.
4. `BootReceiver` reschedules all active alarms after device reboot or clock/timezone changes.

> **Battery Optimization Note**: Aggressive OEM battery-optimization policies may delay background alarms on some devices. Users should exclude Medicine Reminder from battery restrictions for best reliability.

## Permissions Required
- `android.permission.POST_NOTIFICATIONS` (Android 13+ runtime permission)
- `android.permission.SCHEDULE_EXACT_ALARM` (Android 12+ exact alarm scheduling)
- `android.permission.RECEIVE_BOOT_COMPLETED` (reschedule after reboot)
- `android.permission.VIBRATE` (notification vibration)

## Testing Instructions
Run local JVM unit tests:
```powershell
.\gradlew.bat testDebugUnitTest
```
For end-to-end device/emulator verification:
1. Grant notification and exact-alarm permissions when prompted on the Dashboard.
2. Add a medicine with multiple reminder times and verify it appears on Today's Schedule and the Schedule screen.
3. Wait for a scheduled notification, test **Snooze**, **Dismiss** (verify status remains Pending/Snoozed), and **Mark as Taken** (verify status updates to Taken in Dashboard & History).
4. Pause/resume and delete a medicine with confirmation.
5. Reboot the emulator/device (`adb reboot`) and verify active reminders are rescheduled.

## Screenshots
_Add screenshots of Dashboard, Add Medicine, Schedule, History, and Settings here after running on an emulator or device._
