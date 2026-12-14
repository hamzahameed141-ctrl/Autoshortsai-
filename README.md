# AutoShorts AI (Android starter project)

A free Android starter app (Kotlin + Jetpack Compose + AndroidX Media3 Transformer).

## Current prototype functionality
- Dark AutoShorts AI home screen
- Select a local video using Android's system picker
- Choose 30, 45, or 60 second clip duration
- Choose 5, 8, or 10 clips
- Export sequential MP4 clips from the selected video
- YouTube URL field for reference; it does not download YouTube streams

**Important:** This is an early MVP, not the full AI product yet. The current clip placement is evenly spaced, not AI-selected. Automatic highlight detection, speech-to-text captions, vertical reframing, and direct YouTube ingestion from an authorized source require further implementation. Use only videos you own or have permission to edit.

## Build an APK
1. Install Android Studio (Hedgehog or newer) and Android SDK Platform 35.
2. Open this folder in Android Studio.
3. Allow Gradle sync to finish.
4. Select Build > Build Bundle(s) / APK(s) > Build APK(s).
5. The debug APK will be under `app/build/outputs/apk/debug/`.

Package: `com.autoshorts.ai`  
Minimum Android: 8.0 (API 26)
