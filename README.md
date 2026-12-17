# Equalizer

A 12-band audio equalizer for Android 13 and later, featuring dedicated bass and treble controls, precise gain adjustment, and a built-in limiter.

Customize your listening experience by adjusting individual frequencies and applying equalization settings to compatible audio sessions across your device.

## Features

- **12-band graphic equalizer:** Fine-tune individual audio frequencies.
- **Bass and treble controls:** Adjust low and high frequencies independently.
- **Adjustable gain:** Set gain values from −10 to +10 dB.
- **Precise adjustments:** Enter gain values with one decimal place.
- **Built-in limiter:** Helps prevent distortion when boosting multiple frequency bands.
- **Import and export settings:** Save, restore, and share your equalizer settings.
- **Reset gains:** Restore all gain values to 0 dB.

| | |
|--------------------|--------------------|
| ![Screenshot 1](assets/screenshot1.png) | ![Screenshot 2](assets/screenshot2.png) |

## Frequency Bands

The graphic equalizer provides 12 adjustable frequency bands:

| Unit | Center frequencies |
|---|---|
| Hz | 40, 60, 90, 120, 300, 500, 800 |
| kHz | 1, 3, 5, 10, 16 |

Dedicated tone controls are also available:

- **Bass:** 80 Hz.
- **Treble:** 12 kHz.

## Usage

1. Start playing music and enable **Global equalizer**.
2. Select a frequency in the **Bands** grid and adjust its slider, or use the dedicated **Tone** controls for bass and treble.
3. Drag the sliders or tap a dB value to enter a precise gain.
4. Enable **Limiter** to help prevent audio distortion.
5. Open the three-dot menu and tap **Reset gains** to restore all gain values to 0 dB.

Gain values can be entered using either a decimal point or comma and are rounded to one decimal place when applied.

## Import and Export Settings

Open the three-dot menu in the top app bar to import or export your equalizer settings.

- **Import settings:** Load and apply previously saved equalizer settings.
- **Export settings:** Save your current equalizer settings as a JSON file (`equalizer.json`) for later use or sharing.

Saved settings include all 12 frequency band gains, bass and treble gains, and the limiter state.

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
