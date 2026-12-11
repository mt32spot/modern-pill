# Modern Pill

**English:** [README.md](README.md)

Módulo Xposed / LSPosed que sustituye el icono de batería de la barra de estado por una píldora limpia:

![Modern Pill en la barra de estado](docs/battery-pill.png)

*Barra de estado con la píldora al 81 %, cargando.*

- Paquete: `dev.matt.modernpill`
- Versión: 2.1-modern (versionCode 13)
- Hecho por Matt. Compatible con One UI 5 y One UI 6.

---

## 1. Qué hace

- **Píldora en lugar del icono.** El porcentaje va dentro, en estilo recortado como One UI 7.
- **Color por nivel.** Verde, amarillo y rojo.
- **Carga.** Rayo blanco y una animación suave mientras el teléfono carga.
- **Ahorro de energía.** Una hoja indica que el modo está activo.
- **Aviso de batería baja.** Un pulso corto cuando el nivel baja del umbral que elijas.
- **App de ajustes.** Cuatro pestañas: Inicio, Apariencia, Barra y Más.
- **Cambios al instante.** SystemUI lee los ajustes en el momento. Casi nada necesita reinicio.
- **Seguro.** No escribe nada en `/system`. Si un hook falla, queda el icono original.

## 2. Requisitos

| Dato | Valor |
|---|---|
| Android | 8.0 o superior (minSdk 26) |
| SystemUI | One UI 5 o One UI 6 |
| Framework | LSPosed (Zygisk o Riru) u otro framework Xposed |
| Root | Solo para ejecutar LSPosed |

Probado en un **Galaxy S23 (SM-S911B)**, Android 14, One UI 6.1.1, Zygisk-LSPosed.

## 3. Instalación

1. Instala el APK:
   ```bash
   adb install -r app-debug.apk
   ```
2. Abre **LSPosed Manager** → **Módulos** → activa **Modern Pill**.
3. En el ámbito del módulo, marca **System UI** (`com.android.systemui`).
4. Reinicia SystemUI:
   ```bash
   adb shell killall com.android.systemui
   ```
   o reinicia el teléfono.
5. Abre **Modern Pill** y cambia los ajustes. La barra de estado se actualiza al momento.

Para deshacerlo: desactiva el módulo en LSPosed y reinicia SystemUI.

## 4. Compilación

Necesitas JDK 17 y Android SDK 34. El proyecto no trae Gradle wrapper, así que usa Gradle 8.7:

```bash
gradle :app:assembleDebug --no-daemon
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

El repo también tiene un flujo de GitHub Actions (`.github/workflows/build.yml`). Cada push compila el APK y lo sube como artefacto `modern-pill-apk`.

## 5. Ajustes

| Pestaña | Qué puedes cambiar |
|---|---|
| **Inicio** | Píldora, animaciones, rayo de carga y porcentaje dentro. También una vista previa de la barra en vivo. |
| **Apariencia** | Estilo del número (recortado, un color, dividido), ahorro (hoja o amarillo), relleno al cargar, tamaño (70–140 %), umbral de batería baja, color de carga y botón de estilo recomendado. |
| **Barra** | Margen lateral extra de la barra de estado (0–28 dp), aplicado al momento. |
| **Más** | Modo oscuro de la app, radio de notificaciones y Ajustes rápidos (apagado por defecto), registro de dimensiones y restablecer valores. |

La app tiene textos en español e inglés. El chip del idioma en la cabecera los cambia al momento.

## 6. Cómo funciona

```
App Modern Pill ──escribe──▶ ConfigProvider (SharedPreferences, directBootAware)
                                     │ ContentObserver
                                     ▼
SystemUI: PillHook ──▶ BatteryMeterView ──▶ PillDrawable (canvas, recorte, animaciones)
              ├── UiHook ──▶ Resources.getDimension* (notificaciones, Ajustes rápidos)
              └── StatusBarTweaks ──▶ status_bar_contents (margen lateral)
```

- `PillDrawable` dibuja la píldora: 26 dp de ancho (32 dp con rayo u hoja) y 14 dp de alto.
- `PillHook` engancha los métodos reales de `BatteryMeterView`, con respaldos para One UI 5 y 6.
- Cada hook va dentro de `try/catch`. Si falla, queda el icono original.

Estructura del código:

```
app/src/main/java/dev/matt/modernpill/   MainActivity, hooks, drawable y config
app/src/main/res/                        interfaz por código, textos (es/en), colores, iconos
xposedstub/                              stubs de la API Xposed, solo para compilar
docs/                                    captura y notas de desarrollo
```

## 7. Notas de compatibilidad

- `PillHook` usa la unión de los nombres de método de One UI 5 y One UI 6. Los que no existen simplemente no enganchan.
- Respaldos de campos: `mBatteryIconView` / `mBatteryMeterIconView` / `mBatteryView`, y `mBatteryPercentView` / `mBatteryPercentageView` / `mPercentage`.
- `UiHook` conserva los nombres comprobados en One UI 6 y añade alias de AOSP y One UI 5.
- `StatusBarTweaks` usa el id AOSP `status_bar_contents`, presente en las dos versiones.

## 8. Historial

| Versión | Cambio |
|---|---|
| v0.2 | Animaciones |
| v0.3 | App de ajustes |
| v0.4 | Retoques de notificaciones y Ajustes rápidos |
| v0.4.2 | Config en `ConfigProvider` |
| v0.5.0 | Aspecto One UI 7 |
| v0.6.0 | Deslizadores de barra, registro de dimensiones |
| v0.7.0 | Número recortado, presets, margen extra |
| v0.8.0 | Adaptado al SM-S911B / One UI 6.1.1 (revisado por ADB root) |
| v1.0 | Pill UI de Matt: icono vectorial, interfaz nueva, soporte de One UI 5 y 6 |
| v2.0 | Paquete nuevo `dev.matt.modernpill`, nombre *Modern Pill*, español e inglés, modo oscuro |
| **v2.1** | **Sistema de diseño propio, vista previa a tamaño real, filas pulsables, confirmación al restablecer** |

## 9. Créditos

- Basado en [oneui7-battery](https://github.com/mastergivealt/oneui7-battery) de mastergivealt.
- Adaptado, rediseñado y mantenido por **Matt**.
- Probado en un Galaxy S23 real. El análisis del dispositivo está en [docs/development-notes.md](docs/development-notes.md).
