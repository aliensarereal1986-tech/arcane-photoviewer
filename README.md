# Photo Slideshow

A minimal Android slideshow app built with Kotlin and Jetpack Compose.

## Features

- **Photo slideshow** from your device's photo library (MediaStore), newest first, with a smooth crossfade transition.
- **Adjustable speed** — a slider sets how long each photo stays on screen, from 1 to 60 seconds.
- **Built-in audio player** — plays the music stored on your device as a backing playlist: play/pause, next/previous track, shuffle, and a tappable track list.
- Tap anywhere on the slideshow to show or hide the controls.
- Play/pause and skip the slideshow manually with the arrow buttons.

## Requirements

- Android 8.0 (API 26) or newer
- Android Studio (Koala or newer recommended) with JDK 17

## Build and run

1. Open the project folder in Android Studio.
2. Let Gradle sync (Android Studio downloads the right Gradle and Android SDK versions automatically).
3. Run the `app` configuration on a device or emulator.

Or from the command line (with the Android SDK installed):

```bash
./gradlew assembleDebug
```

If `./gradlew` is not present, generate it with `gradle wrapper --gradle-version 8.9` (Gradle 8.9 or newer), or just build from Android Studio.

## Permissions

On first launch the app asks for:

- `READ_MEDIA_IMAGES` and `READ_MEDIA_AUDIO` on Android 13+
- `READ_EXTERNAL_STORAGE` on Android 12 and below

If you deny them, a "Grant access" button appears so you can approve later from the app or system settings.

## Known limitations

- Music pauses when the app goes to the background (no foreground service / notification controls).
- Partial photo access (Android 14 "Select photos") shows an empty library unless full access is granted.
