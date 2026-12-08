# Ecualizador

Ecualizador para Android 13 o posterior con 14 bandas, controles de graves y agudos y un limitador. La app aplica los ajustes a las sesiones de audio compatibles mientras se reproduce música.

## Ajustar el sonido

1. Reproduce una canción y activa **Ecualizador global**.
2. Ajusta graves y agudos o pulsa **Mostrar las 14 bandas** para editar una frecuencia concreta.
3. Arrastra el deslizador o toca el valor en dB para escribir una ganancia entre −10 y +10 dB. Puedes usar coma o punto decimal. Al pulsar **Aplicar**, el valor se redondea a un decimal.
4. Usa **Restablecer ganancias** para volver a 0 dB en las bandas, graves y agudos.

Las frecuencias centrales son 40, 60, 80, 100, 120, 300, 500 y 800 Hz, y 1, 3, 5, 10, 12 y 16 kHz.

## Guardar y recuperar una configuración

Pulsa el icono de carpeta de la barra superior y elige **Exportar configuración** o **Importar configuración**. El archivo JSON de versión 2 guarda las 14 frecuencias en orden, sus ganancias, los graves, los agudos y el estado del limitador. La importación valida el archivo antes de aplicar los ajustes y conserva el estado del interruptor principal.

## Detectar música que ya está sonando

Si el reproductor no comunica su sesión al activar el ecualizador, puedes habilitar la detección avanzada. Con la app instalada, la depuración USB activada y el teléfono conectado, ejecuta este comando y vuelve a activar el ecualizador:

```sh
adb shell pm grant com.jmdev.app.equalizer android.permission.DUMP
```

La disponibilidad de efectos depende del reproductor y del dispositivo.

## Compilar y probar

Desde la raíz del proyecto, con el SDK de Android configurado:

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

El APK de depuración se genera en `app/build/outputs/apk/debug/app-debug.apk`.
