# Ecosystem — Android-bici (CLI-only)

**Proyecto:** `Android-bici`
**Plataforma objetivo:** Android (Kotlin)
**Metodología:** Spec-First, desarrollo desde CLI (Linux Mint)
**Fase:** Preparación de ecosistema / herramientas previas a implementación

---

## 1. Objetivo
Este documento define el ecosistema necesario para **construir, compilar, probar e instalar** la app Android `Android-bici` **usando únicamente CLI** (sin depender de herramientas gráficas como Android Studio).

La app debe funcionar **sin Internet** y usa GNSS + Text-to-Speech.

---

## 2. Decisión Principal (CLI-first)
El sistema de build oficial será:
```text
Gradle Wrapper
```

Todo el desarrollo y verificación se hará desde terminal con:
- `./gradlew ...`
- `adb ...`
- herramientas del Android SDK instaladas por CLI (`sdkmanager`)

> El editor de código es libre (CLI o GUI externa). Este documento no requiere plugins embebidos en herramientas tipo “Visual Code”.

---

## 3. Componentes del Ecosistema (sin emulador)
| Componente | Decisión |
|---|---|
| IDE | Ninguno requerido (CLI-only) |
| Lenguaje | Kotlin |
| UI | Jetpack Compose (solo framework de código) |
| Build | Gradle Wrapper provisto en el proyecto |
| SDK Android | Instalado vía **Command-line Tools** + `sdkmanager` |
| JDK | Preferir JDK 17 |
| Dispositivo | Teléfono Android real (GNSS/TTS/background) |
| Herramientas CLI | `adb`, `logcat`, `sdkmanager`, `./gradlew` |
| OS de desarrollo | Linux Mint 22.3 (Ubuntu Noble) |

---

## 4. Instalación de dependencias en Linux Mint 22.3 Zena (solo CLI)

### 4.1 Requisitos base (apt)
```bash
sudo apt update
sudo apt install -y \
  ca-certificates curl wget git unzip zip \
  build-essential \
  openjdk-17-jdk-headless \
  udev
```

---

## 5. Instalación de Android SDK en Linux Mint 22.3 (solo CLI)

### 5.1 Ruta recomendada del SDK
Instalar en:
```text
~/opt/android-sdk
```

### 5.2 Descargar e instalar Command-line Tools
```bash
mkdir -p ~/opt/android-sdk/cmdline-tools
cd ~/opt/android-sdk/cmdline-tools

curl -L -o commandlinetools-linux_latest.zip \
  https://dl.google.com/android/repository/commandlinetools-linux_latest.zip

unzip -q commandlinetools-linux_latest.zip
```

El zip descomprime un directorio `cmdline-tools/`. Reordénalo para que `sdkmanager` funcione:
```bash
rm -rf latest
mv cmdline-tools latest
```

Estructura esperada:
```text
~/opt/android-sdk/
└── cmdline-tools/
    └── latest/
        └── bin/
```

### 5.3 Variables de entorno (en la sesión)
```bash
export ANDROID_SDK_ROOT="$HOME/opt/android-sdk"
export PATH="$ANDROID_SDK_ROOT/cmdline-tools/latest/bin:$ANDROID_SDK_ROOT/platform-tools:$PATH"
```

Para que sea permanente, añade lo anterior a tu `~/.bashrc` (o equivalente) y recarga.

### 5.4 Instalar paquetes con `sdkmanager`
1) Listar paquetes disponibles:
```bash
sdkmanager --list
```
2) Aceptar licencias:
```bash
yes | sdkmanager --licenses
```
3) Instalar lo mínimo para compilar (ajusta API/build-tools a tu proyecto):
```bash
sdkmanager \
  "platform-tools" \
  "platforms;android-34" \
  "build-tools;34.0.0"
```

> Si tu `compileSdk`/`buildToolsVersion` en Gradle difiere, instala los valores exactos correspondientes.

---

## 6. Verificación del ecosistema (terminal)
```bash
java -version
adb version
adb devices
./gradlew --version
```

Cuando exista el proyecto:
```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew installDebug
```

Logs:
```bash
adb logcat
```

---

## 7. Teléfono Android físico (imprescindible)
Para validar requisitos clave:
- velocidad real desde GNSS
- mensajes TTS cada 15 s y 1 min
- ejecución en background mediante ForegroundService
- interrupción cortable por audio externo

---

## 8. Configuración del teléfono para pruebas (sin GUI en PC)
Pasos en el teléfono:
1. Configuración → Acerca del teléfono → tocar 7 veces “Número de compilación”.
2. Activar “Opciones de desarrollador”.
3. Activar “Depuración USB”.
4. Conectar por USB.
5. Aceptar clave RSA.

Validar desde CLI:
```bash
adb devices
```

---

## 9. Criterios de Aceptación del Ecosistema
| ID | Criterio | Resultado esperado |
|---|---|---|
| ECO-001 | JDK disponible | `java -version` compatible |
| ECO-002 | SDK CLI listo | `sdkmanager --list` funciona |
| ECO-003 | Platform tools disponibles | `adb version` funciona |
| ECO-004 | Build reproducible | `./gradlew assembleDebug` funciona |
| ECO-005 | Tests unitarios | `./gradlew testDebugUnitTest` pasa |
| ECO-006 | Lint | `./gradlew lintDebug` pasa (o no introduce nuevos errores) |
| ECO-007 | Dispositivo accesible | `adb devices` muestra el teléfono como `device` |

---

## 10. Relación con el flujo Spec-First
Orden actualizado:
1. `Requirements.md` — aprobado
2. `Design.md` — aprobado
3. `Task.md` — pendiente/aprobación
4. `Ecosystem.md` — este documento (pendiente de aprobación)
5. Instalación/verificación del ecosistema (CLI)
6. Implementación
7. Build, tests y validación real

---

## 11. Decisión de Avance
No se instalarán componentes ni se iniciará implementación hasta que este documento sea aprobado por el usuario.
