# Cifra (`NoctuaCalculadora`)

Calculadora privada de **alta precisión** y **100% offline** del ecosistema **Noctua Security** (`com.noctuasilens.calculadora`), construida en Kotlin + Jetpack Compose + Material 3 sobre [`noctua-core`](https://github.com/RacostaM4/noctua-core).

## Características principales
- **Motor matemático `BigDecimal` (`DECIMAL128`):** precisión decimal exacta (ej. `0.1 + 0.2 = 0.3`), sin errores de punto flotante binario.
- **Modo Básico y Científico (1 toque):** `+`, `−`, `×`, `÷`, `%` contextual, paréntesis, multiplicación implícita, `^`, `√` (Newton-Raphson), `n!`, `sin/cos/tan` (`DEG`/`RAD`), `ln`, `log`, `π` y `e`.
- **Ergonomía de pulgar:** teclas amplias (`>= 56dp`), pantalla `Space Mono` con `tabular-nums` (`tnum`), copiado rápido al portapapeles y retroalimentación háptica `NoctuaHaptics`.
- **Historial local cifrado opcional:** protegido con **AES-256-GCM** y `AndroidKeyStore`, desactivable y borrable en 1 toque.
- **3 personalidades visuales** (`CLASSIC`, `MANGA`, `TACTICAL`), 4 temas WCAG AA, `FLAG_SECURE`, recorrido interactivo `NoctuaSpotlightOverlay` y pantalla estándar `NoctuaAboutScreen`.
- **Bilingüe ES/EN** con cambio instantáneo en Ajustes.

## Garantías de privacidad
- **0 permiso `android.permission.INTERNET`**.
- **0 analítica, publicidad o telemetría**.
- **`android:allowBackup="false"`**.
- Compatible con Android 8.0–16 (`minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`) y builds reproducibles F-Droid (`dependenciesInfo` desactivado).

## Compilación local
Requiere el repositorio hermano `../noctua-core` y JDK 17/21 + Android SDK 36:
```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug --no-daemon
```

## Privacidad y soporte
- **Aviso de Privacidad (LFPDPPP):** https://racostam4.github.io/NoctuaCalculadora/privacy.html
- **Soporte:** `soporte@noctuasecurity.org`
- **Privacidad / ARCO:** `privacidad@noctuasecurity.org`
