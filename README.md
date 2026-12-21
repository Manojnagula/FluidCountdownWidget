# Fluid Countdown Android Widget

A native Android home-screen widget for the period **2 December 2026 → 2 February 2027**, using local midnight on the device for both endpoints.

## Included
- Large, resizable home-screen widget.
- Circular clipped liquid fill with a wave-shaped surface.
- Blue/cyan/purple fluid while remaining time is above 25%.
- Red/pink fluid at or below 25% remaining.
- Remaining days, hours and minutes.
- Recalculates from the current device clock, so it remains correct after a missed refresh.

## Important Android widget limitation
Android launchers control widget refresh and do not support continuous per-second animation in a normal `RemoteViews` widget. This project refreshes on widget updates and uses WorkManager's 15-minute periodic schedule (subject to Android battery optimisations). The wave is redrawn at each refresh. The displayed countdown is therefore not a per-second ticking clock.

## Build with Android Studio
1. Install Android Studio (a current stable version) and Android SDK Platform 35.
2. Extract the ZIP.
3. In Android Studio choose **Open** and select the `FluidCountdownWidget` folder.
4. Allow Gradle sync. If prompted, install the Android SDK Build-Tools and Platform 35.
5. Select **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
6. Find the APK at `app/build/outputs/apk/debug/app-debug.apk`.

## Install on Realme Narzo 70 5G (Android 16)
1. Transfer `app-debug.apk` to your phone.
2. Open it in Files and allow installation from that source if Android asks.
3. Install **Fluid Countdown**.
4. Long-press an empty area of the home screen.
5. Open **Widgets → Fluid Countdown**.
6. Drag the widget onto the home screen. Resize it to a large 4×4-style area if your launcher offers handles.
7. If it appears stale, remove and add it again, or wait for the next widget refresh.

## Change the dates
Edit the constants at the top of `FluidCountdownWidget.kt`:
- `START_YEAR`, `START_MONTH`, `START_DAY`
- `END_YEAR`, `END_MONTH`, `END_DAY`

Months use normal numbering (January = 1, December = 12).

## Notes
- The widget uses device local time. Changing the phone's time zone changes the local-midnight boundaries.
- The app does not request network, location, storage, or exact-alarm permissions.
- WorkManager periodic work has a 15-minute minimum interval and may be delayed by Doze/battery optimisation.
