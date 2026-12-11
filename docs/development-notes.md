# Notas de desarrollo (ES)

Datos del dispositivo y del SystemUI que motivaron esta versión. Sirven para adaptar el módulo a otro firmware.

## 1. Dispositivo de prueba (verificado con `adb root`)

| Dato | Valor |
|---|---|
| Modelo | SM-S911B (Galaxy S23 global) |
| Board / device | dm1q / `dm1qxxx` |
| Android | 14 (SDK 34) |
| One UI | 6.1.1 (`ro.build.version.oneui=60101`) |
| Build | `UP1A.231005.007.S911BXXS8CYBD` |
| Parche de seguridad | 2025-03-01 |
| Resolución / densidad | 1080×2400, densidad física 480 (override 510) |
| ABI | arm64-v8a |
| Root | KernelSU (`context=u:r:ksu:s0`), SELinux Enforcing |
| Framework | Zygisk-LSPosed (`org.lsposed.manager`) |
| SystemUI | `versionCode=34`, `versionName=14`, APK de 73 MB con 3 dex |

> El bootloader reporta `G781BXXSIHYJ2`, de otro modelo. Es un valor cruzado y no afecta a los hooks: los nombres de clase salen del `SystemUI.apk` real del teléfono.

## 2. Verificación del SystemUI real

Se extrajo el `SystemUI.apk` y se decompiló con dexdump, apktool y aapt.

### 2.1 `com.android.systemui.battery.BatteryMeterView`

| Campo | Tipo | Uso |
|---|---|---|
| `mBatteryIconView` | `ImageView` | se cambia su drawable por `PillDrawable` |
| `mBatteryPercentView` | `SwitchableDoubleShadowTextView` | se oculta y se lee su color |
| `mTextColor` | `int` | color de respaldo |
| `mLevel`, `mCharging` | `int`, `boolean` | estado |

Métodos que existen: `updatePercentText`, `updateShowPercent`, `setPercentShowMode`,
`scaleBatteryMeterViews`, `onDarkChanged`, `updateColors`, `onConfigurationChanged`,
`updateContentDescription`, `setPercentTextAtCurrentLevel`, `getBatteryPercentViewText`.

Métodos del repo original que **no** existen en este firmware y se eliminaron:
`updateDrawable`, `setColorsFromContext`, `onBatteryLevelChanged`, `onPowerSaveChanged`,
`onDensityOrFontScaleChanged`, `setForceShowPercent`, `onAttachedToWindow`, `onDetachedFromWindow`.

### 2.2 Consecuencias

- `PillHook.APPLY_AFTER` solo contiene métodos reales.
- `onAttachedToWindow` / `onDetachedFromWindow` se enganchan en `android.view.View`, filtrando por clase.
- Se añadió un hook de constructores para aplicar la píldora desde el primer dibujo.
- `scaleBatteryMeterViews()` cambia los `LayoutParams` del icono; `fitIcon()` modifica solo ancho y alto sobre ese mismo objeto y conserva los márgenes de Samsung.
- `com.android.systemui.statusbar.policy.Clock` y `PhoneStatusBarView` existen, así que los hooks de la barra siguen siendo válidos.

### 2.3 Dimens

Existen en este firmware: `notification_corner_radius`, `notification_corner_radius_small`,
`notification_scrim_corner_radius`, `sec_notification_scrim_corner_radius`,
`notification_panel_background_radius`, `notification_children_padding`,
`notification_children_container_margin_top`, `notification_children_container_top_padding`,
`notification_children_collapsed_bottom_padding`, `notification_side_paddings`,
`notification_shade_content_margin_horizontal`, `qs_corner_radius`,
`qs_detail_button_background_radius`, `sec_brightness_slider_corner_radius`,
`sec_brightness_background_corner_radius`, `qs_content_horizontal_padding`,
`status_bar_padding_start`, `status_bar_padding_end`, `status_bar_icon_padding`,
`status_bar_system_icon_spacing`, `status_bar_clock_size`.

Nombres propios de Samsung añadidos a `UiHook.NAMES`:
`sec_notification_shelf_more_view_background_radius`, `notification_panel_margin_horizontal`,
`sec_qs_detail_background_corner_radius`, `sec_qs_detail_background_radius`,
`sec_qs_button_badge_background_rectangle_radius`, `sec_qs_detail_items_side_padding`,
`status_bar_horizontal_padding`, `sec_style_qs_header_status_bar_side_padding`,
`signal_cluster_battery_padding`, `signal_indicator_to_icon_frame_spacing`,
`status_bar_system_icon_padding_end`, `sec_status_bar_clock_size`.

## 3. Verificación en el teléfono

- `gradle :app:assembleDebug` → **BUILD SUCCESSFUL** (Gradle 8.7, AGP 8.5.2, JDK 17).
- Instalación con `adb install -r` sobre la versión anterior, sin perder ajustes.
- Tras `killall com.android.systemui`, el log de LSPosed muestra:
  ```
  [ModernPill] hooked N methods on BatteryMeterView (+View attach/detach)
  [ModernPill] UI tweaks: hooked N Resources methods
  [ModernPill] status bar contents found: RelativeLayout#status_bar_contents
  ```
- Los logs de LSPosed están en `/data/adb/lspd/log/modules_<fecha>.log`, no en logcat.
- Ajustes guardados: `adb shell content query --uri content://dev.matt.modernpill.cfg`.
- `adb input tap` por red a veces falla en controles pequeños. Mejor usar `uiautomator dump` y pulsar por `bounds`.

## 4. Problemas conocidos

- One UI 6.1.1 no tiene dialog de batería a pantalla completa; la vista previa dibuja su propia barra.
- Si otra app sustituye el icono de batería, los dos se pelean por el mismo `ImageView`.
