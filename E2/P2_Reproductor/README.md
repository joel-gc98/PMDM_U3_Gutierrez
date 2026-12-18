# Demo P2 · El reproductor como máquina de estados

Sesión 2 (04/12).

MediaPlayer con `prepareAsync()`, escuchadores de preparado, fin y error, barra de progreso sincronizada y un disco que gira solo mientras suena (ObjectAnimator).

## Qué remarcar

- Cada cambio de estado aparece en pantalla y en Logcat (`tag:P2`): INACTIVO › PREPARANDO › PREPARADO › REPRODUCIENDO…
- Llamar a un método en un estado no válido lanza `IllegalStateException`: por eso se comprueba el estado antes.
- «Cargar pista rota» abre un archivo dañado a propósito: salta `onError` y la app no se cierra.
- La animación se pausa y reanuda con el audio: `pause()` / `resume()` del Animator.

## Fuentes oficiales

- [Android Developers · MediaPlayer (referencia y diagrama de estados)](https://developer.android.com/reference/android/media/MediaPlayer)
- [Android Developers · MediaPlayer overview](https://developer.android.com/media/platform/mediaplayer)
- [Android Developers · Animación de propiedades](https://developer.android.com/develop/ui/views/animations/prop-animation)
