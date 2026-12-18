# Demo P1 · Sonidos: SoundPool y MediaPlayer

Sesión 1 (01/12).

Tres efectos cortos con **SoundPool** y una pista de música con **MediaPlayer** (play, pausa y stop).

## Cómo probarlo

1. Abrir la carpeta en Android Studio (File › Open) y ejecutar **app**.
2. Pulsar los tres efectos varias veces seguidas: se solapan (máx. 4 a la vez).
3. Play › Pausa › Play continúa; Stop › Play empieza desde el principio.

## Qué remarcar

- SoundPool carga en memoria y suena al instante: ideal para efectos de menos de unos segundos.
- MediaPlayer va leyendo el archivo: ideal para música y pistas largas.
- La carga de SoundPool es asíncrona: `setOnLoadCompleteListener` avisa cuando cada efecto está listo.
- `release()` en `onDestroy()`: el audio usa recursos nativos que el recolector de basura no libera.
- Logcat con el filtro `tag:P1` muestra cada paso.

## Fuentes oficiales

- [Android Developers · MediaPlayer overview](https://developer.android.com/media/platform/mediaplayer)
- [Android Developers · SoundPool (referencia)](https://developer.android.com/reference/android/media/SoundPool)
- [Android Developers · AudioAttributes (referencia)](https://developer.android.com/reference/android/media/AudioAttributes)
- [Android Developers · Formatos multimedia admitidos](https://developer.android.com/media/platform/supported-formats)
