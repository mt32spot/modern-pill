# Modern Pill

**Español:** [README.es.md](README.es.md)

An Xposed / LSPosed module that replaces the battery icon in the status bar with a clean pill:

![Modern Pill in the status bar](docs/battery-pill.png)

*Status bar with the pill at 81 %, charging.*

- Package: `dev.matt.modernpill`
- Version: 2.1-modern (versionCode 13)
- Made by Matt. Works on One UI 5 and One UI 6.

---

## 1. Features

- **Pill instead of an icon.** The percentage sits inside the pill, cut-out style like One UI 7.
- **Color by level.** Green, yellow and red.
- **Charging.** A white bolt and a light animation while the phone charges.
- **Power saving.** A leaf shows that the mode is on.
- **Low battery warning.** A short pulse when the level goes under your threshold.
- **Settings app.** A small app with four tabs: Home, Look, Status and More.
- **Live changes.** SystemUI reads the settings at once. No reboot for most options.
- **Safe.** Nothing is written to `/system`. If a hook fails, the stock icon stays.

## 2. Requirements

| Item | Value |
|---|---|
| Android | 8.0 or newer (minSdk 26) |
| SystemUI | One UI 5 or One UI 6 |
| Framework | LSPosed (Zygisk or Riru) or another Xposed framework |
| Root | Needed only to run LSPosed |

Tested on a **Galaxy S23 (SM-S911B)**, Android 14, One UI 6.1.1, Zygisk-LSPosed.

## 3. Install

1. Install the APK:
   ```bash
   adb install -r app-debug.apk
   ```
2. Open **LSPosed Manager** → **Modules** → enable **Modern Pill**.
3. In the module scope, select **System UI** (`com.android.systemui`).
4. Restart SystemUI:
   ```bash
   adb shell killall com.android.systemui
   ```
   or reboot the phone.
5. Open **Modern Pill** and change the settings. The status bar updates at once.

To undo it: disable the module in LSPosed and restart SystemUI.

## 4. Build

Requirements: JDK 17 and Android SDK 34. The project has no Gradle wrapper, so use Gradle 8.7:

```bash
gradle :app:assembleDebug --no-daemon
```

The APK is at `app/build/outputs/apk/debug/app-debug.apk`.

The repo also has a GitHub Actions workflow (`.github/workflows/build.yml`). Each push builds the APK and uploads it as the artifact `modern-pill-apk`.

## 5. Settings

| Tab | What you can change |
|---|---|
| **Home** | Pill on/off, animations, charging bolt, percentage inside the pill. Also a live preview of the status bar. |
| **Look** | Number style (cut-out, one color, split), power saving style (leaf or yellow), charging fill, size (70–140 %), low battery threshold, charging color, recommended style button. |
| **Status** | Extra side margin of the status bar (0–28 dp), applied at once. |
| **More** | App dark mode, notification and Quick Settings radius (off by default), dimension log, reset to defaults. |

The app has Spanish and English texts. The language chip in the header changes the language at once.

## 6. How it works

```
Modern Pill app ──writes──▶ ConfigProvider (SharedPreferences, directBootAware)
                                     │ ContentObserver
                                     ▼
SystemUI: PillHook ──▶ BatteryMeterView ──▶ PillDrawable (canvas, cut-out, animations)
              ├── UiHook ──▶ Resources.getDimension* (notifications, Quick Settings)
              └── StatusBarTweaks ──▶ status_bar_contents (side margin)
```

- `PillDrawable` draws the pill: 26 dp wide (32 dp with bolt or leaf), 14 dp high.
- `PillHook` hooks the real methods of `BatteryMeterView`, with fallbacks for both One UI 5 and One UI 6.
- Every hook is inside `try/catch`. A failure keeps the stock icon.

Source layout:

```
app/src/main/java/dev/matt/modernpill/   MainActivity, hooks, drawable, config
app/src/main/res/                        layouts by code, strings (es/en), colors, icons
xposedstub/                              small Xposed API stubs, compile only
docs/                                    screenshot and development notes
```

## 7. Compatibility notes

- `PillHook` uses the union of the One UI 5 and One UI 6 method names. Missing names simply do not hook.
- Field fallbacks: `mBatteryIconView` / `mBatteryMeterIconView` / `mBatteryView`, and `mBatteryPercentView` / `mBatteryPercentageView` / `mPercentage`.
- `UiHook` keeps the names checked on One UI 6 and adds AOSP / One UI 5 aliases.
- `StatusBarTweaks` uses the AOSP id `status_bar_contents`, present in both versions.

## 8. Version history

| Version | Change |
|---|---|
| v0.2 | Animations |
| v0.3 | Settings app |
| v0.4 | Notification and Quick Settings tweaks |
| v0.4.2 | Config moved to `ConfigProvider` |
| v0.5.0 | One UI 7 look |
| v0.6.0 | Status bar sliders, dimension log |
| v0.7.0 | Cut-out number, presets, extra margin |
| v0.8.0 | Fixed for SM-S911B / One UI 6.1.1 (checked over ADB root) |
| v1.0 | Pill UI by Matt: vector icon, new app UI, One UI 5 and 6 support |
| v2.0 | New package `dev.matt.modernpill`, name *Modern Pill*, Spanish and English, dark mode |
| **v2.1** | **Own design system, live preview at real pill size, whole-row taps, reset confirmation** |

## 9. Credits

- Based on [oneui7-battery](https://github.com/mastergivealt/oneui7-battery) by mastergivealt.
- Adapted, restyled and maintained by **Matt**.
- Tested on a real Galaxy S23. The device analysis is in [docs/development-notes.md](docs/development-notes.md) (Spanish).
