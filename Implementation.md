# Implementation — Android-bici

## Comandos ejecutados (CLI)

- `set -e
  src=/home/carlos/workspace/_proyectos_/Android-velocimetro
  dst=/home/carlos/workspace/_proyectos_/Android-bici
  # ensure dst non-empty
  mkdir -p "$dst"
  # Copy gradle wrapper and config
  cp -f "$src/build.gradle.kts" "$dst/build.gradle.kts"
  cp -f "$src/settings.gradle.kts" "$dst/settings.gradle.kts"
  cp -f "$src/gradle.properties" "$dst/gradle.properties"
  cp -f "$src/gradlew" "$dst/gradlew"
  cp -f "$src/gradlew.bat" "$dst/gradlew.bat"
  rm -rf "$dst/gradle"
  cp -r "$src/gradle" "$dst/gradle"
  # Copy app module
  rm -rf "$dst/app"
  cp -r "$src/app" "$dst/app"
  # Make gradlew executable
  chmod +x "$dst/gradlew"

  echo "Copied base project into Android-bici"`

- `set -e
  cd /home/carlos/workspace/_proyectos_/Android-bici
  ./gradlew testDebugUnitTest --no-daemon`

- `echo "ANDROID_HOME=$ANDROID_HOME"; echo "ANDROID_SDK_ROOT=$ANDROID_SDK_ROOT"; ls -al ~ | head`

- `ls -al ~/opt || true; ls -al ~/opt/android-sdk || true; ls -al /opt || true; ls -al /usr/local || true`

- `ls -al /home/carlos/opt/android-sdk | head`

- `set -e
  cd /home/carlos/workspace/_proyectos_/Android-bici
  ./gradlew testDebugUnitTest --no-daemon`

- `set -e
  cd /home/carlos/workspace/_proyectos_/Android-bici
  ./gradlew assembleDebug --no-daemon`
- `set -e
  cd /home/carlos/workspace/_proyectos_/Android-bici
  ./gradlew lintDebug --no-daemon`
## Cambios funcionales implementados

- Scheduler en `SpeedAnnounceService` con ticks cada 5 s (muestreo), anuncios a 15 s y 60 s (promedio 60 s de muestras válidas).
- Formateo y truncado (1 decimal, sin redondeo) en `SpeedFormatter`.
- Mensajes TTS exactos en `TtsMessageBuilder`.
- Skip de ticks si TTS está hablando (no se acumulan en cola).
- AudioFocus para ser cortable: parada en `AUDIOFOCUS_LOSS`.
- UI MVP con solo 2 botones: "Iniciar anuncios" / "Detener anuncios".
- Tests unitarios para truncado, ventana promedio y builder de mensajes.
