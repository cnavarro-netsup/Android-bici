# Contexto de la sesión — Android-bici (Hermes)

Este documento resume **todo el contexto relevante** para que otro equipo pueda continuar el proyecto `Android-bici` en otra sesión de Hermes.

---

## 1) Ubicación del proyecto
- Repo: **`~/workspace/_proyectos_/Android-bici`**
- Archivos de especificación:
  - `Requirements.md`
  - `Design.md`
  - `Task.md`
  - `Ecosystem.md`
- Archivos de control de implementación:
  - `Implementation.md`

---

## 2) Especificación (Requirements.md) — reglas clave
### Cadencia y muestreo
- Muestrear velocidad cada **5 s**.
- Anunciar cada **15 s**: usando **la velocidad más reciente** del último cálculo válido.
- Anunciar cada **1 min**: usando
  - el **último cálculo** de ese minuto (más reciente al momento de emitir)
  - + **promedio** de los **últimos 60 s**, calculado con **solo muestreos válidos**.

### Casos “sin datos”
- Si la velocidad no puede calcularse por falta de datos GNSS: **"Velocidad no disponible"**.
- Si no existe promedio por falta de **muestras válidas** en la ventana de 60 s: **"Promedio no disponible"** (y el mensaje de 1 minuto debe ser solo ese texto).

### Mensajes TTS exactos
- Conversión: m/s → km/h.
- Formato numérico: **1 decimal truncado** (no redondeo clásico).
- Plantillas:
  - Cada 15 s (cuando haya velocidad):
    - **"{V} punto {D} kilómetros por hora"**
  - Cada 1 min (cuando haya promedio):
    - **"{V_actual} punto {D_actual} kilómetros por hora promedio de {V_promedio} punto {D_promedio} kilómetros por hora"**

### Concurrencia TTS vs ticks
- Si un tick de anuncio ocurre mientras el TTS está hablando:
  - **se omite el tick**
  - **no se recupera**
  - se pierde hasta el **próximo tick previsto**.

### Audio
- Estrategia: **cortable** (interrumpible por audio externo).
- Requisito: solicitar audio focus **transitorio** (no ducking).
- Al recibir `AUDIOFOCUS_LOSS`:
  - detener/cancelar TTS
  - descartar anuncios pendientes del tick.

### Background
- Debe operar en background mediante **ForegroundService**.

---

## 3) Diseño (Design.md) — arquitectura
- Basado en `Android-velocimetro` (proyecto probado).
- Arquitectura recomendada (alto nivel):
  - `ForegroundService` con scheduler interno **5/15/60**
  - `GnssLocationClient` usando `LocationManager.GPS_PROVIDER`
  - `SpeedWindow` para ventana de 60 s con promedio sobre muestras válidas
  - `SpeedFormatter` con conversión y truncado
  - `TtsMessageBuilder` y `TtsController`
  - `AudioFocusController` para “cortable”
- Regla de skip de ticks por TTS `isSpeaking`.

---

## 4) Tareas y progreso (Task.md)
- Se marcaron como completadas:
  - **Task 1–23**
  - **Task 25–31**
  - **Task 32**
- Pendientes:
  - **Task 24**: pruebas instrumentadas/manuales para “cortable” (llamadas/WhatsApp)
  - **Task 33**: validación manual mínima en dispositivo real

---

## 5) Ecosystem.md — desarrollo sin GUI (CLI-only)
- `Ecosystem.md` fue modificado para:
  - **usar CLI-only** (sin Android Studio ni emulador)
  - incluir instalación del **Android SDK** vía **Command-line Tools** en `~/opt/android-sdk`
  - mantener verificación y build/test via `./gradlew` y `adb`

---

## 6) Implementación realizada (código y verificación)
### Artefacto de build debug
- APK generado:
  - `app/build/outputs/apk/debug/app-debug.apk`

### Verificaciones ejecutadas (comandos reales)
1. Tests unitarios:
   - `./gradlew testDebugUnitTest --no-daemon` → BUILD SUCCESSFUL
2. Lint:
   - `./gradlew lintDebug --no-daemon` → inicialmente FALLÓ por lint
   - se corrigió el manifiesto y luego:
   - `./gradlew lintDebug --no-daemon` → BUILD SUCCESSFUL
3. Build:
   - `./gradlew assembleDebug` (ya estaba OK en el port inicial)

### Corrección aplicada tras lint
- Lint fallaba porque la combinación de `foregroundServiceType="location"` y permisos exigía además permisos específicos.
- Cambios en:
  - `app/src/main/AndroidManifest.xml`
- Se agregaron:
  - `android.permission.ACCESS_COARSE_LOCATION`
  - `android.permission.FOREGROUND_SERVICE_LOCATION`

---

## 7) Estructura de paquetes / applicationId (para transferir a celular)
- `applicationId`: **`com.example.androidbici`**
- Uso en ADB:
  - desinstalar: `adb uninstall com.example.androidbici`
  - instalar: `adb install -r app-debug.apk`

---

## 8) Cómo instalar en un celular real (sin riesgos especiales)
1) Activar en el teléfono:
- Opciones de desarrollador → Depuración USB
- Aceptar RSA
2) Verificar conexión:
- `adb devices`
3) Instalar APK (debug):
- `adb install -r app/build/outputs/apk/debug/app-debug.apk`

**¿Es peligroso?**
- En general **no** si el APK lo generaste tú localmente y no proviene de internet.
- Aun así, la app solicita permisos de ubicación y usa foreground service/TTS; eso conlleva riesgos normales de privacidad/uso de hardware.

---

## 9) Qué queda por hacer (próximo paso recomendado)
- Completar **Task 24**:
  - validar “cortable” en el mundo real (llamada/WhatsApp) y confirmar que el TTS se corta.
- Completar **Task 33**:
  - validar cadencia (15 s y 1 min) + mensajes con promedio.

Si necesitas ayuda para estructurar el “checklist de campo” para Task 24/33, lo preparo en formato de pasos medibles.

---

## 10) Git / GitHub (commit + push)
- Commit creado (repo inicial): `8f2bc0ca96b2d5a82210627ffec8271b4b436fb6`
- Se agregó `.gitignore` para evitar incluir `local.properties`, `.gradle/` y outputs `build/`.
- Se corrigió el `AndroidManifest.xml` para que `lintDebug` pase agregando:
  - `android.permission.ACCESS_COARSE_LOCATION`
  - `android.permission.FOREGROUND_SERVICE_LOCATION`
- Confirmaciones finales:
  - `./gradlew testDebugUnitTest` → BUILD SUCCESSFUL
  - `./gradlew lintDebug` → BUILD SUCCESSFUL
  - `./gradlew assembleDebug` → (OK en el port inicial)
- Repo público creado y push:
  - https://github.com/cnavarro-netsup/Android-bici

