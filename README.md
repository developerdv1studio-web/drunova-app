# Drunova

App de música para Android. **Basada en [BitChord](https://github.com/kushagrasinghx/BitChord)**, de Kushagra Singh y colaboradores, y distribuida bajo la misma licencia: **GNU GPL v3.0** (ver [LICENSE](LICENSE)).

Drunova no es la app oficial de BitChord ni está avalada por sus autores.

## Versión modificada

Esta es una versión modificada de BitChord (cambios de diciembre de 2026). Entre otros:

- nombre, icono y colores propios;
- interfaz del reproductor, menús, Ajustes y cambio de cuenta rediseñados;
- vídeo a pantalla completa en el reproductor;
- listas «Me gusta» en el dispositivo y panel para guardar en listas;
- modo ligero para dispositivos antiguos y descargas con Wi-Fi o datos;
- actualizaciones desde la página de Drunova.

El README original se conserva en [README-BitChord.md](README-BitChord.md).

## Compilar

Necesitas JDK 17 y el SDK de Android (indica su ruta en `local.properties`, con `sdk.dir=`). Para firmar, copia `keystore.properties.example` a `keystore.properties` con tu propia clave.

```
./gradlew :app:assembleProdRelease -Pbitchord.bundleWear=false
```

Los APK de cada versión están en [Releases](https://github.com/developerdv1studio-web/drunova-app/releases); el código de cada una lleva la misma etiqueta desde la v1.0.21.
