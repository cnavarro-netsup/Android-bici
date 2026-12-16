# Design — Android-bici (GNSS velocidad + voz)

**Proyecto:** `Android-bici`  
**Objetivo del diseño:** definir arquitectura y componentes para una app Android (Kotlin) que lea velocidad desde GNSS del teléfono y anuncie por TTS:
- cada **15 s**: velocidad más reciente
- cada **1 min**: velocidad más reciente + promedio (últimos 60 s)

Este diseño reutiliza decisiones probadas del proyecto `Android-velocimetro` (conversión m/s→km/h, `LocationManager.GPS_PROVIDER`, formato con 1 decimal y enfoque Spec-First), adaptándolas a voz, background y control de audio.

---

## 1. Requisitos cubiertos (toma como fuente `Requirements.md`)
- Unidad: **km/h** con **1 decimal truncado**.
- Mensajes TTS en **español** y plantillas exactas con **“punto”**.
- Muestreo de velocidad cada **5 s**; emisión 15 s / 60 s.
- Promedio: usa **solo muestreos válidos** dentro de los últimos **60 s**.
- Si no existe promedio: **"Promedio no disponible"**.
- Si no hay velocidad válida en el tick de 15 s: **"Velocidad no disponible"**.
- Concurrencia TTS: si un tick ocurre mientras el TTS habla, **se omite** y **no se recupera** hasta el próximo tick.
- Audio: la app es **cortable** (prioridad baja) y debe interrumpirse/cortarse por audio externo.
- Background: permitir funcionamiento mediante **foreground service** con temporizadores dentro del servicio.
- UI MVP: solo **2 botones**: "Iniciar anuncios" y "Detener anuncios".

---

## 2. Resumen de decisiones técnicas
| Área | Decisión |
|---|---|
| Plataforma | Android nativo (Kotlin) |
| UI | Jetpack Compose (recomendado para MVP por rapidez y claridad) |
| Arquitectura | MVVM simple: `ViewModel` + `UiState` + capa de dominio/scheduler |
| Fuente de ubicación | `LocationManager.GPS_PROVIDER` (GNSS explícito) |
| Cadencia | Temporizadores **dentro de ForegroundService** (no `AlarmManager`/`WorkManager`) |
| Conversión/format | Basado en `Android-velocimetro`: m/s→km/h + **1 decimal truncado** con `Locale.US` |
| TTS | `TextToSpeech` con control de reproducción y cancelación SOLO por stop externo (no por ticks) |
| Audio priority | Audio focus **transitorio** para ser **cortable** |

---

## 3. Arquitectura general
### Componentes
1) **UI (Compose)**
- Muestra estado mínimo (opcional).
- Dispara intents/acciones al `ForegroundService`:
  - iniciar anuncios
  - detener anuncios

2) **ViewModel**
- Mantiene `UiState` (p.ej. estado: corriendo/detenido/permiso/gnss/tts).
- Opcionalmente refleja el estado reportado por el servicio.

3) **ForegroundService (núcleo de cadencia)**
- Recibe acciones start/stop.
- Arranca `GnssLocationClient`.
- Ejecuta un scheduler interno:
  - cada **5 s**: intenta registrar un **muestreo válido** (si existe velocidad válida)
  - cada **15 s**: dispara un evento TTS con el último cálculo válido o mensaje "Velocidad no disponible"
  - cada **60 s**: dispara evento TTS con velocidad más reciente + promedio (si hay muestreos válidos); si no, "Promedio no disponible"

4) **GnssLocationClient**
- Encarna `LocationManager` y suscribe listener para `LocationManager.GPS_PROVIDER`.
- Publica (interna/observablemente) `Location.speed` cuando esté disponible.

5) **SpeedSampler / SpeedWindow**
- Guarda el último cálculo válido de velocidad (con timestamp).
- Mantiene una ventana temporal para el promedio (solo muestras válidas):
  - reduce/limpia muestras fuera de (t-60s, t]

6) **TtsController**
- Inicializa TTS (español).
- Gestiona reproducción con una regla estricta:
  - si TTS está hablando, **el evento de tick se omite** (no se interrumpe)
  - cuando TTS finaliza, la siguiente emisión permitida será el **próximo tick** previsto por scheduler.
- Integra audio focus:
  - al perder audio focus por evento externo, **detener TTS** (cortable).

---

## 4. Flujo de ejecución
### 4.1 Inicio
1. Usuario pulsa **"Iniciar anuncios"**.
2. UI solicita permisos si faltan (o delega a sistema/Activity según implementación).
3. ForegroundService entra en modo running.
4. Se inicia GnssLocationClient.
5. Se comienza el ciclo:
   - tick cada 5 s: (muestreo)
   - tick cada 15 s: (emisión velocidad)
   - tick cada 60 s: (emisión velocidad + promedio)

### 4.2 Parada
1. Usuario pulsa **"Detener anuncios"**.
2. ForegroundService detiene temporizadores.
3. GnssLocationClient se detiene.
4. TtsController se detiene/cancela.

---

## 5. Fuente GNSS: `GnssLocationClient`
### Decisiones
- Usar `LocationManager` y `LocationManager.GPS_PROVIDER`.
- Permitir parámetros iniciales conservadores:
  - `minTimeMs`: 500–1000 ms (afinable)
  - `minDistanceMeters`: 0 (para no filtrar)

### Manejo de “sin velocidad”
- Se considera muestreo **válido** solo si:
  - `location.hasSpeed()` o equivalente (según API)
  - `speed` es finita y >= 0 (clamp a 0 si se desea robustez)

---

## 6. Conversión y formato numérico (basado en `Android-velocimetro`)
### 6.1 Conversión
- `kmh = mps * 3.6`

### 6.2 Truncado a 1 decimal
- Regla: truncar (no redondear) a 1 decimal.
- Para robustez: asegurar `speed>=0`.
- Formato para el texto:
  - usar `Locale.US` para controlar el separador numérico.

> Nota: los mensajes TTS deben construir la frase usando la lógica “{entero} punto {decimal}” según tu Requirements (no rely en cómo TTS interprete el separador del número).

---

## 7. Promedio de últimos 60 segundos
### Datos
- Cada 5 s se intenta capturar una muestra.
- Si la muestra es válida, se agrega: `(timestamp, speedKmh)`.
- Limpieza: al computar promedio, remover muestras con `timestamp <= now-60s` según la convención temporal elegida.

### Regla
- promedio = promedio de **muestras válidas** dentro del intervalo.
- Si no hay ninguna muestra válida: promedio no existe.

### Caso de 1 minuto
- Si promedio existe:
  - se emite el texto de 1 minuto usando:
    - `{V_actual}`: último valor válido disponible en ese momento (si no existe, usar el último válido previo o, si no hay ninguno, tratar como “Promedio no disponible”).
    - `{V_promedio}`: promedio calculado.
- Si promedio no existe:
  - emitir **solo**: **"Promedio no disponible"**.

---

## 8. Scheduler (ticks y concurrencia TTS)
### 8.1 Cadencia
- Tick de muestreo: cada **5 s**
- Tick de anuncio velocidad: cada **15 s**
- Tick de anuncio 1 minuto: cada **60 s**

### 8.2 Regla de omisión al solaparse con TTS
- Si llega un evento de anuncio mientras el TTS está hablando:
  - **se omite** el evento
  - **no se recupera**
  - se espera al **próximo tick** previsto.

### 8.3 Implementación recomendada
- Mantener un flag `isSpeaking` en `TtsController` actualizado con `UtteranceProgressListener`.
- El scheduler al disparar evento:
  - si `isSpeaking==true` → skip
  - si `isSpeaking==false` → `speak()` con `utteranceId` único

---

## 9. TTS y mensajes (plantillas exactas)
### 9.1 Plantilla de 15 segundos
- Si hay velocidad válida (1 decimal truncado):
  - **"{V} punto {D} kilómetros por hora"**
- Si no hay velocidad válida:
  - **"Velocidad no disponible"**

### 9.2 Plantilla de 1 minuto
- Si existe promedio:
  - **"{V_actual} punto {D_actual} kilómetros por hora promedio de {V_promedio} punto {D_promedio} kilómetros por hora"**
- Si no existe promedio:
  - **"Promedio no disponible"** (solo eso)

### 9.3 Español
- Configurar `TextToSpeech` con locale **es-ES**.

---

## 10. Audio: “cortable” con Audio Focus
### Objetivo
- Ser cortable: llamadas/mensajes/otros audios del sistema deben interrumpir la app.

### Decisiones
- Solicitar `AudioFocusRequest` con comportamiento **transitorio** (no ducking) para permitir interrupción.
- Al recibir `AUDIOFOCUS_LOSS` (o evento equivalente según API):
  - parar/cancelar TTS en curso
  - descartar anuncio pendiente del tick actual (no “reintentar” automáticamente)

---

## 11. Background: ForegroundService (mejor solución)
### Por qué
- La cadencia de 5 s/15 s es estricta; no se debe depender de `AlarmManager`/`WorkManager`.

### Diseño
- Al iniciar anuncios:
  - iniciar ForegroundService con notificación persistente (canal dedicado)
  - el scheduler vive dentro del servicio.
- Al detener:
  - parar servicio y cancelar notificación.

---

## 12. UI (MVP)
- Pantalla con solo 2 botones:
  - **Iniciar anuncios**
  - **Detener anuncios**

El resto de estados (permiso GNSS, TTS inicializado, etc.) puede mostrarse como texto opcional o logs; pero **la UI MVP no debe añadir más botones**.

---

## 13. Pruebas y validación (mínimas y útiles)
### Unitarias
- Conversión m/s→km/h y **truncado 1 decimal**.
- Formateo de texto "{entero} punto {decimal} kilómetros por hora".
- Promedio con ventana temporal y exclusión de muestras inválidas.
- Regla de “si no hay promedio => Promedio no disponible”.

### Instrumentadas / manual
- Permisos y estados GNSS.
- Interrupción por llamada/WhatsApp para confirmar “cortable”.
- Validación del skip de ticks si el TTS dura más de 15 s (debe omitir y no recuperar).

---

## 14. Trazabilidad rápida Requirements → Design
- Cadencia 5/15/60 s → ForegroundService scheduler (Secciones 4 y 8)
- Promedio de últimos 60 s con muestreos válidos → SpeedWindow (Sección 7)
- Mensajes exactos con “punto” → TtsController (Sección 9)
- Omisión si TTS habla → bandera `isSpeaking` + skip (Sección 8.2)
- Cortable por audio externo → AudioFocus transitorio + stop (Sección 10)
- Background permitido → ForegroundService (Sección 11)

---

## 15. Decisiones pendientes (si aparecen, se aclaran antes de code)
- Convención exacta para inclusión/exclusión de muestras en el intervalo (t-60s, t].
- Cómo derivar `{V_actual}` si el tick de 1 minuto ocurre cuando la última muestra válida es antigua.
- Parámetros concretos `minTimeMs`/`minDistanceMeters` para estabilidad en bicicleta.
