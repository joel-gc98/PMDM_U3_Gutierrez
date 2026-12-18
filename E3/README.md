# E3 · Reproductor de vídeo (Media3 ExoPlayer)

**Proyecto:** P3_Video  
**Entrega:** `UD3/E3`  
**Lenguaje de la plantilla:** Java 17 (se conserva el lenguaje del proyecto original).

## Niveles completados

- [x] **Nivel 1:** `PlayerView` reproduce `video_prueba.mp4` desde `res/raw` al abrir la aplicación. La URI se construye con `android.resource://` y el identificador `R.raw.video_prueba`.
- [x] **Nivel 2:** lista con el vídeo local y Big Buck Bunny por HTTPS mediante `setMediaItems`; botones Anterior/Siguiente; título y estado en español.
- [x] **Reto:** subtítulos `subtitulos.vtt` asociados al vídeo local; mensajes de error comprensibles; botón Reintentar; conservación del índice, posición y estado de reproducción al girar.

## Implementación

- `MainActivity.java`: crea ExoPlayer en `onStart()` y lo libera en `onStop()`. Registra `Player.Listener` para escuchar estados, cambios de pista y errores.
- `activity_main.xml`: contiene `PlayerView`, título, estado y botones de navegación, selección de vídeo y reintento.
- `res/raw/video_prueba.mp4`: vídeo local.
- `res/raw/subtitulos.vtt`: subtítulos WebVTT en español.
- `AndroidManifest.xml`: incluye el permiso `INTERNET` necesario para el vídeo remoto.
- `app/build.gradle.kts`: `androidResources { noCompress.add("vtt") }` evita comprimir el recurso VTT.

## Secuencia de estados observada / esperada en Logcat

Al preparar un vídeo local, la secuencia habitual es:

```text
Estado: En espera       (IDLE)
Estado: Cargando…       (BUFFERING)
Estado: Listo           (READY)
```

Al finalizar el contenido:

```text
Estado: Terminado       (ENDED)
```

La secuencia puede repetirse al cambiar de elemento o preparar de nuevo el reproductor. En caso de error de red, ExoPlayer notifica `onPlayerError`; la aplicación muestra el mensaje y el botón **Reintentar**. Al reintentar se vuelve a llamar a `prepare()`.

## Captura

![Captura de E3](captura_e3.png)

## Pruebas antes de entregar

1. Ejecutar la app y comprobar que el vídeo local se reproduce y aparecen sus subtítulos.
2. Pulsar **Vídeo en red** y comprobar la reproducción con conexión.
3. Probar **Anterior** y **Siguiente**.
4. Activar modo avión, seleccionar el vídeo en red y comprobar el mensaje de error y el botón **Reintentar**.
5. Desactivar modo avión y pulsar **Reintentar**.
6. Girar el dispositivo durante la reproducción y comprobar que vuelve al mismo vídeo y posición.
7. Añadir una captura de la app y, si es posible, otra de Logcat a este README antes de subirlo.

## Explicación de conceptos

- **ExoPlayer:** motor de reproducción; no es la vista visible.
- **PlayerView:** interfaz que presenta el vídeo, controles, indicador de carga y subtítulos.
- **MediaItem:** representa cada contenido reproducible y sus metadatos/subtítulos.
- **Player.Listener:** recibe los cambios de estado y los errores.
- **Guardar/restaurar:** se guardan índice, posición y `playWhenReady`; al recrear la Activity se reconstruye la lista y se prepara el reproductor en el punto guardado.
