package es.prometeo.pmdm.ud3.p2;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.SeekBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import es.prometeo.pmdm.ud3.p2.databinding.ActivityMainBinding;

/**
 * E2 · Lista de reproducción que no se rompe con errores.
 *
 *  NIVEL 1 → barra de progreso que avanza y permite saltar + tiempo 0:12 / 0:20.
 *  NIVEL 2 → lista circular de pistas, Anterior/Siguiente, "2/4 · Título" y paso automático.
 *  RETO    → una pista rota se avisa y se salta sin cerrar la app, el disco gira
 *            solo mientras suena y la pista actual se mantiene al girar la pantalla.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "E2";
    private static final String CLAVE_INDICE = "indice";

    // Los estados de la máquina de estados del MediaPlayer, con nombres propios
    private enum Estado { INACTIVO, PREPARANDO, PREPARADO, REPRODUCIENDO, PAUSADO, COMPLETADO, ERROR }

    private ActivityMainBinding binding;
    private MediaPlayer player;
    private ObjectAnimator giro;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Estado estado = Estado.INACTIVO;

    // ---------- NIVEL 2: la lista ----------
    private final List<Pista> pistas = new ArrayList<>();
    private int indice = 0;                       // posición de la pista actual en la lista
    private boolean reproducirAlPreparar = false; // ¿arranca sola cuando esté preparada?

    // ---------- RETO: evita un bucle infinito si TODAS las pistas fallan ----------
    private int erroresSeguidos = 0;

    // Cada cambio de estado se ve en pantalla y en Logcat (filtro: tag:E2)
    private void setEstado(Estado nuevo) {
        estado = nuevo;
        binding.txtEstado.setText(getString(R.string.estado, nuevo.name()));
        Log.d(TAG, "Estado › " + nuevo);
    }

    // NIVEL 1: cada 200 ms se lee la posición y se mueve la barra
    private final Runnable actualizador = new Runnable() {
        @Override
        public void run() {
            if (player != null && estado == Estado.REPRODUCIENDO) {
                binding.seek.setProgress(player.getCurrentPosition());
                binding.txtTiempo.setText(tiempo(player.getCurrentPosition(), player.getDuration()));
            }
            handler.postDelayed(this, 200);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // NIVEL 2: la lista. La última es la pista dañada (RETO)
        pistas.add(new Pista(getString(R.string.titulo_pista1), R.raw.pista1));
        pistas.add(new Pista(getString(R.string.titulo_pista2), R.raw.pista2));
        pistas.add(new Pista(getString(R.string.titulo_pista3), R.raw.pista3));
        pistas.add(new Pista(getString(R.string.titulo_pista_rota), R.raw.pista_rota));

        // RETO: si la pantalla se ha girado, recuperamos la pista que sonaba
        if (savedInstanceState != null) {
            indice = savedInstanceState.getInt(CLAVE_INDICE, 0);
        }

        // Animación de propiedad: rotación infinita y a velocidad constante
        giro = ObjectAnimator.ofFloat(binding.imgDisco, View.ROTATION, 0f, 360f);
        giro.setDuration(4000);
        giro.setRepeatCount(ValueAnimator.INFINITE);
        giro.setInterpolator(new LinearInterpolator());

        binding.btnPlayPausa.setOnClickListener(v -> {
            switch (estado) {
                case PREPARADO:
                case PAUSADO:
                case COMPLETADO:
                    reproducir();
                    break;
                case REPRODUCIENDO:
                    pausar();
                    break;
                default:
                    Toast.makeText(this, getString(R.string.no_disponible, estado.name()),
                            Toast.LENGTH_SHORT).show();
            }
        });

        // NIVEL 2: Anterior / Siguiente (la lista es circular, ver irAPista)
        binding.btnAnterior.setOnClickListener(v -> irAPista(indice - 1));
        binding.btnSiguiente.setOnClickListener(v -> irAPista(indice + 1));

        // NIVEL 1: al mover la barra con el dedo, la música salta a ese punto
        binding.seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                // fromUser = true solo cuando lo mueve la persona (no cuando avanza sola)
                if (fromUser && puedeBuscar()) {
                    player.seekTo(progress);
                    binding.txtTiempo.setText(tiempo(progress, sb.getMax()));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) { }

            @Override
            public void onStopTrackingTouch(SeekBar sb) { }
        });

        cargarPista(false);   // al abrir, la pista queda lista pero sin sonar
    }

    // =====================================================================
    // NIVEL 2 · Lista circular
    // =====================================================================

    /** Va a la pista pedida. Con el resto (%) la lista es circular en los dos sentidos. */
    private void irAPista(int nuevoIndice) {
        indice = (nuevoIndice + pistas.size()) % pistas.size();
        cargarPista(true);    // al saltar, la pista empieza a sonar sola
    }

    private void cargarPista(boolean reproducir) {
        reproducirAlPreparar = reproducir;
        Pista pista = pistas.get(indice);
        binding.txtPista.setText(getString(R.string.pista_posicion,
                indice + 1, pistas.size(), pista.getTitulo()));
        Log.d(TAG, "Cargo pista " + (indice + 1) + "/" + pistas.size() + " · " + pista.getTitulo());
        preparar(pista.getResId());
    }

    // =====================================================================
    // MediaPlayer
    // =====================================================================
    private void preparar(int resId) {
        liberar();
        Uri uri = Uri.parse("android.resource://" + getPackageName() + "/" + resId);
        player = new MediaPlayer();
        player.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build());

        // Ya se puede reproducir: ajustamos la barra y, si toca, arrancamos
        player.setOnPreparedListener(mp -> {
            erroresSeguidos = 0;
            setEstado(Estado.PREPARADO);
            binding.seek.setMax(mp.getDuration());
            binding.seek.setProgress(0);
            binding.txtTiempo.setText(tiempo(0, mp.getDuration()));
            if (reproducirAlPreparar) reproducir();
        });

        // NIVEL 2: al terminar una pista, empieza sola la siguiente
        player.setOnCompletionListener(mp -> {
            setEstado(Estado.COMPLETADO);
            giro.pause();
            irAPista(indice + 1);
        });

        // RETO: archivo dañado → avisamos, saltamos y devolvemos true (error gestionado)
        player.setOnErrorListener((mp, what, extra) -> {
            Log.e(TAG, "Error del reproductor: what=" + what + " extra=" + extra);
            saltarPistaConError();
            return true;
        });

        try {
            player.setDataSource(this, uri);
            setEstado(Estado.PREPARANDO);
            player.prepareAsync();            // no bloquea la interfaz: avisa en onPrepared
        } catch (IOException e) {
            Log.e(TAG, "No se pudo abrir la pista", e);
            saltarPistaConError();
        }
    }

    /** RETO: avisa de que la pista falla y pasa a la siguiente sin cerrar la app. */
    private void saltarPistaConError() {
        setEstado(Estado.ERROR);
        giro.pause();
        erroresSeguidos++;

        // Si ya han fallado todas las pistas seguidas, paramos (si no, saltaría para siempre)
        if (erroresSeguidos >= pistas.size()) {
            Toast.makeText(this, R.string.error_todas, Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(this,
                getString(R.string.error_pista_saltada, pistas.get(indice).getTitulo()),
                Toast.LENGTH_LONG).show();
        irAPista(indice + 1);
    }

    private void reproducir() {
        player.start();
        setEstado(Estado.REPRODUCIENDO);
        binding.btnPlayPausa.setText(R.string.pausa);
        // RETO: el disco gira solo mientras suena
        if (giro.isStarted()) giro.resume(); else giro.start();
    }

    private void pausar() {
        player.pause();
        setEstado(Estado.PAUSADO);
        binding.btnPlayPausa.setText(R.string.play);
        giro.pause();
    }

    private void liberar() {
        if (player != null) {
            player.release();
            player = null;
        }
        giro.cancel();
        binding.imgDisco.setRotation(0f);
        binding.btnPlayPausa.setText(R.string.play);
        setEstado(Estado.INACTIVO);
    }

    /** seekTo() solo es válido en estos estados; en otros lanza IllegalStateException. */
    private boolean puedeBuscar() {
        return player != null && (estado == Estado.PREPARADO
                || estado == Estado.REPRODUCIENDO
                || estado == Estado.PAUSADO
                || estado == Estado.COMPLETADO);
    }

    // =====================================================================
    // Formato del tiempo (NIVEL 1)
    // =====================================================================
    private static String mmss(int ms) {
        return String.format(Locale.getDefault(), "%d:%02d", ms / 60000, ms / 1000 % 60);
    }

    private static String tiempo(int actualMs, int totalMs) {
        return mmss(actualMs) + " / " + mmss(totalMs);
    }

    // =====================================================================
    // Ciclo de vida
    // =====================================================================
    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(CLAVE_INDICE, indice);   // RETO: mantener la pista al girar
    }

    @Override
    protected void onStart() {
        super.onStart();
        handler.post(actualizador);
    }

    @Override
    protected void onStop() {
        super.onStop();
        handler.removeCallbacks(actualizador);
        if (estado == Estado.REPRODUCIENDO) pausar();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(actualizador);
        liberar();
        super.onDestroy();
    }
}
