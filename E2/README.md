# UD3 · E2 · Lista de reproducción que no se rompe con errores

## Niveles completados

- [x] **Nivel 1** · Barra de progreso que avanza y permite saltar (solo cuando `fromUser` es verdadero), con el tiempo en formato `0:12 / 0:20`.
- [x] **Nivel 2** · Lista circular de pistas con Anterior/Siguiente, texto «2/4 · Título» y paso automático al terminar cada pista.
- [x] **Reto** · `pista_rota.mp3` avisada y saltada sin cerrar la app, disco girando solo mientras suena y pista mantenida al girar la pantalla.

## Captura

![Captura de E2](captura_e2.png)

## Respuesta

### ¿Qué pasa si `onError` devuelve `false`?

Devolver `true` significa «el error ya lo he gestionado yo». Si devuelve `false` (o si no hay ningún `OnErrorListener`), el `MediaPlayer` considera que nadie lo ha gestionado y **llama a `onCompletion`** como si la pista hubiera terminado normalmente.

En esta app tendría un efecto engañoso: la pista rota se trataría como «terminada», pasaría a la siguiente sin avisar de ningún error, y el reproductor quedaría en estado de error sin haberse liberado bien. Por eso `onError` devuelve `true`: yo mismo aviso con un `Toast`, registro el error en Logcat y salto a la siguiente pista.

## Cómo está hecho

- **Nivel 1:** un `Handler` lee `getCurrentPosition()` cada 200 ms y mueve la barra. El tiempo se formatea con `mmss()`. Solo se hace `seekTo()` cuando lo mueve la persona y el reproductor está en un estado donde es válido (si no, lanza `IllegalStateException`).
- **Nivel 2:** una clase `Pista` (título y `resId`) y una `List<Pista>`. Para que sea circular uso el resto: `(indice + tamaño) % tamaño`, que sirve para Anterior y para Siguiente. `onCompletion` llama a `irAPista(indice + 1)`.
- **Reto:**
  - Pista rota: `onError` y el `catch (IOException)` llaman a `saltarPistaConError()`. Un contador de errores seguidos evita un bucle infinito si fallaran todas las pistas.
  - Disco: `ObjectAnimator` sobre `View.ROTATION`; `pause()` y `resume()` lo sincronizan con el audio.
  - Girar la pantalla: el índice de la pista se guarda en `onSaveInstanceState()` y se recupera en `onCreate()`.

Nota: `pista2.mp3` y `pista3.mp3` son copias de `pista1.mp3`.
