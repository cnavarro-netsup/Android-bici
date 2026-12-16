# Task — Android-bici (GNSS velocidad + voz)

**Proyecto:** `Android-bici`

**Plataforma objetivo:** Android (Kotlin, Jetpack Compose recomendado)

**Metodología:** Spec-First, flujo estilo Kiro GUI

**Fase actual:** Preparación de implementación (Design aprobado)

---

## 1. Objetivo de esta fase
Dividir el desarrollo de `Android-bici` en tareas pequeñas, verificables y ejecutables para:
1) Leer velocidad desde GNSS del teléfono.
2) Convertir m/s → km/h y formatear con **1 decimal truncado**.
3) Muestrear cada **5 s**, anunciar cada **15 s** y cada **60 s** (último + promedio de 60 s).
4) Anunciar con **Text-to-Speech** en español con mensajes exactos.
5) Permitir ejecución en **background mediante ForegroundService**.
6) Asegurar **audio cortable** (interrupción por audio externo) y que los **ticks no interrumpan** un TTS en curso.

---

## 2. Gate Spec-First (condiciones para empezar)
La fase de implementación **solo** debe comenzar cuando estén presentes y aprobados:
- `Requirements.md`
- `Design.md`
- (Opcional) `Ecosystem.md` si existe en tu flujo local

---

## 3. Reglas de ejecución para el equipo humano
- No “inventar” comportamientos no especificados: todo lo nuevo debe rastrearse a `Requirements.md` o `Design.md`.
- La lógica de negocio debe estar separada de la UI (dominio + formateo + ventanas temporales + scheduler).
- Cada tarea debe terminar con: **(a)** implementación + **(b)** verificación (tests o validación manual) + **(c)** criterio de calidad.
- Código suficientemente documentado:
  - KDoc en clases y funciones públicas.
  - Comentarios breves en decisiones no obvias (por ejemplo, truncado, skip de ticks, audio focus).

---

## 4. Fase 1 — Creación / base del proyecto Android

### 4.1 Inicialización
- [x] Task 1 - Crear/initiar proyecto Android con Gradle Kotlin DSL y módulo `app/`.
  - **Ref:** Design §2, §3, §4
- [x] Task 2 - Verificar `settings.gradle.kts` incluyendo `:app`.
  - **Ref:** Design §2
- [x] Task 3 - Configurar `app/build.gradle.kts` con plugins Kotlin Android + Compose.
  - **Ref:** Design §2
- [x] Task 4 - Definir `namespace` y `applicationId` (ej. `com.example.androidbici`).
  - **Ref:** Design §2
- [x] Task 5 - Configurar `minSdk` (sugerido: 26 o superior).
  - **Ref:** Design §2

### 4.2 Estructura de paquetes (recomendada)
- [x] Task 6 - Crear paquetes:
  - `ui/` (Compose + pantalla + intents)
  - `service/` (ForegroundService)
  - `gnss/` (GnssLocationClient)
  - `speed/` (SpeedFormatter, SpeedWindow/promedio)
  - `tts/` (TtsController)
  - `audio/` (AudioFocusController)
  - `scheduler/` (Scheduler de 5/15/60)
  - `testutil/` (helpers para tests)
  - **Ref:** Design §3

---

## 5. Fase 2 — Manifest, permisos y UI mínima

- [x] Task 7 - Crear `AndroidManifest.xml`.
  - Debe incluir `ACCESS_FINE_LOCATION`.
  - **Ref:** Requirements §5, Design §11
- [x] Task 8 - Declarar `MainActivity` con orientación vertical fija (portrait).
  - **Ref:** Requirements (UI/Operación), Design §2/§10
- [x] Task 9 - UI MVP: implementar pantalla con **solo 2 botones**:
  - "Iniciar anuncios"
  - "Detener anuncios"
  - **Ref:** Requirements §8, Design §12
- [x] Task 10 - Integrar botones con llamadas al `ForegroundService`:
  - startService (o startForegroundService) en iniciar
  - stopService en detener
  - **Ref:** Design §11, §4

---

## 6. Fase 3 — Capa de dominio: conversión, truncado y texto

### 6.1 Conversión / truncado
- [x] Task 11 - Implementar `SpeedFormatter`:
  - `m/s → km/h` (factor 3.6)
  - truncado a 1 decimal (no redondeo)
  - clamp de negativos a 0 (robustez)
  - formateo numérico con `Locale.US`.
  - **Ref:** Design §6
- [x] Task 12 - Crear tests unitarios de `SpeedFormatter`.
  - **Ref:** Design §13

### 6.2 Ventana temporal para promedio (60 s)
- [x] Task 13 - Implementar `SpeedWindow` (o equivalente):
  - almacenar muestreos válidos `(timestampMs, speedKmhFloat)`
  - mantener sólo muestreos en ventana (t-60s, t]
  - calcular promedio sobre muestreos válidos.
  - **Ref:** Design §7
- [x] Task 14 - Crear tests unitarios para `SpeedWindow`:
  - promedio con diferentes cantidades de muestras válidas (no asumir 12)
  - exclusión de muestras fuera de ventana
  - caso: sin muestras válidas → “no existe promedio”.
  - **Ref:** Requirements §3.4 + Design §7

### 6.3 Generación de mensajes exactos
- [x] Task 15 - Implementar `TtsMessageBuilder` (dominio puro):
  - entrada: (última velocidad o null, promedio o null)
  - salida: texto exacto para 15 s o 60 s.
  - debe respetar plantillas con “punto”:
    - 15 s: `"{V} punto {D} kilómetros por hora"` o `"Velocidad no disponible"`
    - 60 s: si no hay promedio → `"Promedio no disponible"`.
    - si hay promedio → `"{V_actual} punto {D_actual} kilómetros por hora promedio de {V_promedio} punto {D_promedio} kilómetros por hora"`
  - **Ref:** Requirements §3.2–§3.5, Design §9
- [x] Task 16 - Tests unitarios de `TtsMessageBuilder` con casos:
  - velocidad no disponible
  - promedio no disponible
  - promedio disponible con valores variados (incluye 0.0)
  - **Ref:** Design §13

---

## 7. Fase 4 — GNSS: GnssLocationClient

- [x] Task 17 - Implementar `GnssLocationClient` con `LocationManager.GPS_PROVIDER`:
  - start/stop de listener
  - publicar `location.speed` como “válido/no válido”
  - **Ref:** Requirements §2, Design §5
- [x] Task 18 - Integrar manejo seguro de `SecurityException`.
  - **Ref:** Design §5

---

## 8. Fase 5 — ForegroundService + Scheduler (5/15/60)

- [x] Task 19 - Crear `SpeedAnnounceService` (ForegroundService):
  - iniciar en foreground con notificación persistente
  - poseer scheduler interno basado en temporizadores del servicio
  - **Ref:** Requirements §11, Design §11
- [x] Task 20 - Implementar scheduler:
  - tick 5 s: muestrear (si velocidad válida) y alimentar `SpeedWindow`
  - tick 15 s: evento anuncio");
  - tick 60 s: evento anuncio con última velocidad + promedio
  - **Ref:** Requirements §3.2
- [x] Task 21 - Implementar regla de concurrencia con TTS:
  - si TTS está hablando cuando llega un tick de anuncio → omitir ese tick
  - no se recupera; se pierde hasta el próximo tick previsto
  - **Ref:** Requirements §3.2 / §3.5 + Design §8.2

---

## 9. Fase 6 — TTS + Audio Focus “cortable”

- [x] Task 22 - Implementar `TtsController`:
  - inicializar TTS con locale es-ES
  - soportar `speak(text, utteranceId)`
  - exponer `isSpeaking` via `UtteranceProgressListener`
  - **Ref:** Design §9
- [x] Task 23 - Implementar `AudioFocusController`:
  - request de audio focus transitorio (no duck)
  - al perder focus: parar TTS y descartar anuncio pendiente del tick actual
  - **Ref:** Requirements §9–§11 + Design §10
- [ ] Task 24 - Pruebas unitarias para `TtsMessageBuilder` ya cubren mensajes; aquí verificar:
  - pruebas instrumentadas/manuales para “cortable” con llamada/WhatsApp.
  - **Ref:** Requirements §9, Design §10

---

## 10. Fase 7 — Integración final (UI → Service → GNSS → Scheduler → TTS)

- [x] Task 25 - Integrar UI con intents/actions del ForegroundService.
- [x] Task 26 - Integrar GnssLocationClient con scheduler (muestreo cada 5 s).
- [x] Task 27 - Integrar SpeedWindow y cálculos de promedio.
- [x] Task 28 - Integrar TtsMessageBuilder con TtsController.
- [x] Task 29 - Asegurar que "Detener anuncios":
  - detiene scheduler
  - detiene GNSS listener
  - cancela/para TTS
  - **Ref:** Requirements §6

---

## 11. Fase 8 — Tests y validación

- [x] Task 30 - Ejecutar tests unitarios:
  - `./gradlew testDebugUnitTest`
  - **Ref:** Design §13
- [x] Task 31 - Ejecutar build debug:
  - `./gradlew assembleDebug`
- [x] Task 32 - Ejecutar lint:
  - `./gradlew lintDebug`
- [ ] Task 33 - Validación manual mínima (dispositivo real):
  1) Iniciar anuncios → escuchar TTS cada 15 s
  2) Esperar 1 minuto → escuchar anuncio con promedio
  3) Tap “Detener anuncios” → no volver a hablar
  4) Interrupción con llamada/WhatsApp → TTS se corta (cortable)
  5) Verificar que si TTS dura, los ticks se pierden y no se apilan (no backlog)

---

## 12. Criterios de finalización de la fase (Definition of Done)
La fase de generación de código y pruebas podrá considerarse terminada cuando:
- [x] Compila y pasa `testDebugUnitTest`.
- [x] Los mensajes TTS siguen las plantillas exactas con “punto”.
- [x] Promedio usa sólo muestreos válidos (si no hay ninguno → "Promedio no disponible").
- [x] Se cumple la cadencia 5/15/60 dentro del ForegroundService.
- [x] TTS es cortable por audio externo.
- [x] Un tick no interrumpe un TTS en curso: se omite y no se recupera.
- [x] Código está documentado (KDoc + comentarios donde haga falta).

---

## 13. Notas de trazabilidad (rápidas)
- Cadencia 5/15/60 + promedio ventana 60 s: `service/` + `speed/`
- Truncado y formato: `speed/SpeedFormatter` + tests
- Mensajes exactos: `TtsMessageBuilder` + tests
- Skip de ticks por TTS hablando: scheduler + `TtsController.isSpeaking`
- Cortable: AudioFocusController + `AUDIOFOCUS_LOSS`
