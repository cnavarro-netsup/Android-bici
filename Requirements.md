# Requirements — Android (GNSS) velocidad en bici + voz (cada 15 s)

## 1. Objetivo
App Android que use la señal GNSS del teléfono para **leer la velocidad** y **anunciarla por voz**:
- Cada **15 segundos**: anuncia la **velocidad más reciente**.
- Cada **1 minuto**: anuncia la **velocidad más reciente** y además el **promedio de los últimos 60 segundos**.

## 2. Alcance / proveedor GNSS
- La velocidad reportada debe venir de la capacidad de posicionamiento GNSS disponible en el sistema Android.
- **Los detalles del proveedor exacto / API** (p. ej. si se usa `LocationManager`, fused location, o un listener GNSS) se discutirán en la sección **Design**.

## 3. Cálculo y mensajes por voz

### 3.1 Disponibilidad de velocidad (caso “sin datos”)
- Cuando la velocidad **no pueda calcularse** por falta de datos GNSS (p. ej. periodos de “oscuridad” del GNSS), el mensaje periódico de ese periodo debe ser **exactamente**:
  - **"Velocidad no disponible"**

### 3.2 Muestreo y frecuencia
- La app debe **calcular/actualizar** la velocidad cada **5 segundos**.
- Mantiene internamente el **último cálculo** disponible (con su timestamp).
- Emisión:
  - Cada **15 segundos**: emitir **el último cálculo** (del tick de 5 s más reciente).
  - Cada **1 minuto**: emitir **(a)** el último cálculo de ese minuto (más reciente al momento de emitir) y **(b)** el **promedio de los últimos 60 segundos**.

**Definición del “minuto”:** el ciclo de 1 minuto se considera **relativo al inicio** del muestreo (comenzando cuando el usuario pulsa "Iniciar anuncios"), no por reloj de pared, salvo que se decida lo contrario en Design.

**Promedio:**
- El promedio debe calcularse sobre los **muestreos válidos** de los últimos 60 segundos.
- Cada 5 s se intenta generar un muestreo, pero si en un muestreo no hay velocidad válida, **ese muestreo se excluye del promedio**.
- Regla temporal:
  - promedio = promedio de todas las muestras válidas cuyo timestamp cae en **(t-60s, t]** (no se exige llegar a 12 muestreos válidos).

### 3.3 Plantillas de voz
- Cada **15 segundos** (cuando haya velocidad):
  - **"{V} punto {D} kilómetros por hora"**
  - Donde `{V}` es la parte entera de la velocidad con **1 decimal** y `{D}` es el decimal (0-9).
- Cada **1 minuto** (cuando haya promedio):
  - **"{V_actual} punto {D_actual} kilómetros por hora promedio de {V_promedio} punto {D_promedio} kilómetros por hora"**


### 3.4 Ausencia de promedio

**Formato numérico (para todos los anuncios):**
- Debe usarse **solo 1 decimal** por velocidad.
- El “redondeo” debe ser **truncado** (no redondeo clásico). Para velocidades no negativas: truncar a 1 decimal.

- Para el mensaje de **1 minuto**:
  - Si **no existe promedio** porque **no hay muestreos válidos** en la ventana de 60 s, entonces debe emitirse **solo**:
    - **"Promedio no disponible"**
  - (En ese caso, no se debe intentar incluir el valor actual dentro del mensaje de 1 minuto.)

### 3.5 Control de colas y concurrencia (para no acumular audio)
- La app debe asegurar que **no se acumule** una cola de TTS:
  - si llega un nuevo tick mientras se está hablando, **se omite** el tick (no se recupera) y se espera al **próximo tick** previsto.

## 4. Requisitos no funcionales
- **Rendimiento:** el temporizador de 5 s y los ticks de 15 s/60 s no deben bloquear el hilo principal.
- **Consumo:** no recrear objetos pesados (p. ej. TTS) en cada ciclo.
- **Determinismo temporal:** la lógica debe basarse en timestamps para tolerar retrasos del sistema.

## 5. Permisos y configuración (para GNSS + background)
Para permitir GNSS y ejecución en background se requiere (confirmar según API level en Design):
- **Ubicación:** `ACCESS_FINE_LOCATION` (probable; confirmar).
- **Foreground service:** configuración y permisos necesarios para ejecutar en background (según Android version).
- **Notificaciones:** permisos necesarios y canal/configuración para la notificación del foreground service (según Android version).
- **Arquitectura para los ticks:** los temporizadores de **5 s / 15 s / 60 s** deben residir dentro del **foreground service** (o un componente ligado a él), para evitar que el sistema mate el proceso y para mantener una cadencia estable.
- Evitar apoyarse en `AlarmManager`/`WorkManager` para la cadencia de 5 s (no es confiable para este caso).

## 6. Operación y estados
- Al iniciar:
  - Solicitar permisos de ubicación si faltan.
  - Inicializar TTS (español) y esperar a que esté listo antes del primer anuncio.
  - Configurar TTS para que **no se interrumpa** por nuevos ticks; el habla solo se cancela con **"Detener anuncios"** o por **pérdida de audio focus** (evento externo).
- Flujo de control:
  - Botón **"Iniciar anuncios"** inicia el ciclo (muestreo cada 5 s + emisión 15 s/60 s).
  - Botón **"Detener anuncios"** detiene el ciclo, cancela el TTS en curso y deja de programar ticks.

## 7. Requisitos de UI
- Pantalla con **solo 2 botones**:
  1. **Iniciar anuncios**
  2. **Detener anuncios**

(El resto de información en pantalla queda opcional y mínima para MVP, salvo que se decida mostrar estado de permisos/TTS.)

## 8. Audio en auriculares Bluetooth y prioridad mínima
- La app debe funcionar con audio por **auriculares Bluetooth** (el enrutamiento lo gestiona el sistema, pero la app debe solicitar una categoría adecuada para voz).
- La app debe tener **prioridad de audio más baja** para que **cualquier otro mensaje del equipo** (llamadas telefónicas, WhatsApp, mail, etc.) **interrumpa** el audio de la app.

**Requisitos concretos (para implementar en Design):**
- Solicitar audio focus de tipo **transitorio** (no “may duck”) para que la app sea **cortable**.
- Al recibir `AUDIOFOCUS_LOSS`/evento equivalente, **parar** inmediatamente el TTS en curso y descartar el anuncio pendiente del tick.
- No reanudar automáticamente hasta que el usuario vuelva a habilitar anuncios (o hasta el próximo tick permitido por tu lógica, según se decida en Design).

## 9. Casos borde para bici
- Si hay señal GNSS y la velocidad resulta **0 km/h**, el anuncio debe ser el correspondiente (ej. "0 punto 0 kilómetros por hora"), no un mensaje alternativo.
- Dado que es un uso típico de bicicleta, la app no debe introducir “saltos” artificiales: se debe anunciar conforme a los muestreos y el cálculo de promedio (sin suavizados adicionales fuera de lo acordado).

## 10. Criterios de aceptación (MVP)
1. La app inicia muestreo de velocidad cada 5 s al pulsar **"Iniciar anuncios"**.
2. Cada 15 s reproduce por voz la velocidad más reciente con el formato **"{V} punto {D} kilómetros por hora"** (1 decimal truncado).
3. Si la velocidad no está disponible en un tick, reproduce **"Velocidad no disponible"**.
4. Cada 1 minuto reproduce por voz **"{V_actual} punto {D_actual} kilómetros por hora promedio de {V_promedio} punto {D_promedio} kilómetros por hora"** cuando existe promedio.
5. Si para el mensaje de 1 minuto no existe promedio, reproduce **solo** **"Promedio no disponible"**.
6. **"Detener anuncios"** detiene el ciclo y cancela el TTS en curso.
7. La app es interrumpible por audio externo (llamadas/mensajería), sin mantener una cola de enunciados.
8. La app puede operar en background usando el mecanismo de foreground service.

## 11. Decisiones pendientes (se discutirán en Design)
- Elegir proveedor/API GNSS exacto (cómo obtener velocidad real vs estimada del sistema).
- Política de solapamiento TTS con ticks: si TTS está hablando, **no** se interrumpe; se **omite** el tick y se espera al siguiente de oportunidad.
- Estrategia exacta de audio focus de “prioridad mínima” por versión de Android.
- Confirmar permisos requeridos por nivel de API (foreground service + notificaciones). 
