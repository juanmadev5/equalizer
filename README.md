# Equalizer

A 14-band audio equalizer for Android 13 and later, featuring dedicated bass and treble controls, precise gain adjustment, and a built-in limiter.

Customize your listening experience by adjusting individual frequencies and applying equalization settings to compatible audio sessions across your device.

## Features

- **14-band graphic equalizer:** Fine-tune individual audio frequencies.
- **Bass and treble controls:** Adjust low and high frequencies independently.
- **Adjustable gain:** Set gain values from −10 to +10 dB.
- **Precise adjustments:** Enter gain values with one decimal place.
- **Built-in limiter:** Helps prevent distortion when boosting multiple frequency bands.
- **Import and export settings:** Save, restore, and share your equalizer settings.
- **Reset gains:** Restore all gain values to 0 dB.

| | | | | |
|--------------------|--------------------|--------------------|--------------------|--------------------|
| ![Screenshot 1](assets/screenshot1.png) | ![Screenshot 2](assets/screenshot2.png) | ![Screenshot 3](assets/screenshot3.png) | ![Screenshot 4](assets/screenshot4.png) | ![Screenshot 5](assets/screenshot5.png) |

## Frequency Bands

The graphic equalizer provides 14 adjustable frequency bands:

| Unit | Center frequencies |
|---|---|
| Hz | 40, 60, 80, 100, 120, 300, 500, 800 |
| kHz | 1, 3, 5, 10, 12, 16 |

Dedicated tone controls are also available:

- **Bass:** 80 Hz.
- **Treble:** 16 kHz.

## Usage

1. Start playing music and enable **Global equalizer**.
2. Adjust the bass and treble controls, or tap **Show 14 bands** to access individual frequency bands.
3. Drag the sliders or tap a dB value to enter a precise gain.
4. Enable the **Limiter** to help prevent audio distortion.
5. Tap **Reset gains** to restore all gain values to 0 dB.

Gain values can be entered using either a decimal point or comma and are rounded to one decimal place when applied.

## Import and Export Settings

Use the folder icon in the top app bar to manage your equalizer settings.

- **Import settings:** Load and apply previously saved equalizer settings.
- **Export settings:** Save your current equalizer settings for later use or sharing.

Saved settings include all frequency band gains, bass and treble gains, and the limiter state.

## Compatibility

- Android 13 (API level 33) or later.
- Audio effect availability depends on the device and media player.
- Global equalization may not be supported on all devices or audio sessions.

## Build and Test

Make sure the Android SDK and development environment are properly configured.

From the project root, run:

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

The generated debug APK is available at:

```text
app/build/outputs/apk/debug/app-debug.apk
```
