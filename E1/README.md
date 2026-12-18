# UD3 · E1 · Botonera de sonidos con música de fondo

## Niveles completados

- [x] **Nivel 1** · Tres botones de 80 dp que hacen sonar tres efectos con un único `SoundPool` y se solapan.
- [x] **Nivel 2** · Botón Play/Pausa con música en bucle (`MediaPlayer`) y `SeekBar` de volumen 0–100 con porcentaje.
- [x] **Reto** · Velocidad de los efectos 0,5x–2,0x, interruptor «Silencio» y recursos creados en `onStart()` y liberados en `onStop()`.

## Captura

![Captura de E1](captura_e1.png)

## Respuestas

### ¿Qué hace `setMaxStreams()`?

Indica cuántos sonidos puede tener el `SoundPool` **reproduciéndose a la vez** (cada sonido que suena es un *stream*). No tiene que ver con cuántos efectos hay cargados en memoria, sino con cuántos suenan simultáneamente.

Si se pide un sonido nuevo cuando ya hay `maxStreams` sonando, el `SoundPool` para uno de los que suenan para hacer hueco: el de menor prioridad y, si empatan, el más antiguo.

En esta app uso `setMaxStreams(4)`: con 3 botones, el mínimo para que los tres se solapen es 3, y con 4 también se pueden solapar dos pulsaciones del mismo efecto. Si lo pusiera a 1, cada efecto cortaría al anterior y no habría solapamiento.

## Cómo está hecho

- **Nivel 1:** un único `SoundPool` con `setMaxStreams(4)`. Cada botón llama a `soundPool.play(...)` con el id de su efecto. La carga es asíncrona, así que `setOnLoadCompleteListener` avisa cuando cada efecto está listo.
- **Nivel 2:** `MediaPlayer.create()` con `setLooping(true)`. El botón alterna `start()` / `pause()` y cambia su texto. La `SeekBar` va de 0 a 100 y se pasa a 0.0–1.0 con `setVolume()`.
- **Reto:**
  - Velocidad: `SeekBar` de 0 a 15 → `0,5 + progress / 10`, que se pasa como último parámetro de `play()`.
  - Silencio: con el interruptor activo, los efectos suenan con volumen 0 y la música con `setVolume(0, 0)`.
  - Ciclo de vida: `SoundPool` y `MediaPlayer` se crean en `onStart()` y se liberan con `release()` en `onStop()`. Antes de liberar la música guardo su posición para continuar desde ahí.
