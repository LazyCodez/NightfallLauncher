# Nightfall Launcher

A dark, minimalist Android home-screen launcher prototype.

## Features
- Native Android HOME launcher activity
- Live clock and date
- Search installed launchable apps
- Alphabetical app list
- Favourite pinning stored locally
- Dark theme with lavender accent

## Build
Open this folder in Android Studio (JDK 17, Android SDK 36), then run `:app:assembleDebug`.

Or push to GitHub. The included GitHub Actions workflow builds a debug APK on every push to `main`; download it from the run's **Artifacts** section.

## Install and set as default
Install `app-debug.apk` on your Android phone. Press Home and choose **Nightfall**, then select **Always** if you want it as your default launcher.

This is an early native launcher build. Android system widgets, notification dots, gesture replacement, and full icon-pack support are not included yet.
