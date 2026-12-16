# Android-bici

## Motivación
En bicicleta, ver la velocidad en pantalla puede distraer. **Android-bici** lee la velocidad estimada a partir de la señal GNSS del teléfono y la **anuncia por voz** de forma periódica, pensada para que el sistema sea usable en movimiento (sin depender de Internet).

## Qué hace
- Usa **GNSS del teléfono** para obtener la velocidad.
- Convierte a **km/h** y formatea con **1 decimal truncado**.
- Anuncia por TTS:
  - **cada 15 s**: velocidad más reciente
  - **cada 60 s**: velocidad más reciente + **promedio de los últimos 60 s**
- Maneja estados:
  - si no hay velocidad válida: **"Velocidad no disponible"**
  - si no hay promedio válido: **"Promedio no disponible"**
- Corre en **background** con **ForegroundService**.
- Es **cortable por audio externo** (llamadas/WhatsApp/mensajería) mediante audio focus.

## Documentación de especificación
- `Requirements.md`: reglas exactas (mensajes, cadencia, concurrencia, audio)
- `Design.md`: arquitectura y componentes
- `Task.md`: plan de implementación y checklist

## Construir y testear (CLI)
```bash
cd ~/workspace/_proyectos_/Android-bici
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew lintDebug
```

## Instalar en un celular real
1) Activar en el teléfono:
   - Opciones de desarrollador → **Depuración USB**
   - aceptar RSA
2) Verificar conexión:
```bash
adb devices
```
3) Instalar el APK debug:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Permisos esperados
- Ubicación (para obtener velocidad GNSS)
- Foreground service + notificaciones (para ejecución en background)

---

## Licencia
MIT (si no se especifica lo contrario en el repositorio).
