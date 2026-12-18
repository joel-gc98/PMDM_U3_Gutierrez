package es.prometeo.pmdm.ud3.p1;

import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.Bundle;
import android.util.Log;
import android.widget.SeekBar;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

import es.prometeo.pmdm.ud3.p1.databinding.ActivityMainBinding;

/**
 * E1 · Botonera de sonidos con música de fondo.
 *
 *  NIVEL 1 → 3 botones grandes que suenan con UN SOLO SoundPool y se solapan.
 *  NIVEL 2 → Play/Pausa de música en bucle (MediaPlayer) + SeekBar de volumen 0–100.
 *  RETO    → velocidad de los efectos 0,5x–2,0x, interruptor Silencio y
 *            recursos creados en onStart() / liberados en onStop().
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "E1";

    private ActivityMainBinding binding;

    // ---------- SoundPool (efectos) ----------
    private SoundPool soundPool;
    private int idBeep, idBoing, idTambor;
    private int efectosListos = 0;
    private float velocidad = 1.0f;      // RETO: 0.5 – 2.0

    // ---------- MediaPlayer (música) ----------
    private MediaPlayer musica;
    private int posicionMusica = 0;      // para continuar donde se quedó tras onStop
    private int volumenMusica = 50;      // NIVEL 2: 0 – 100

    // ---------- RETO ----------
    private boolean silencio = false;

    // =====================================================================
    // onCreate: solo se enganchan los listeners. Los recursos de audio
    // NO se crean aquí, se crean en onStart() (RETO).
    // =====================================================================
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // ----- NIVEL 1: tres botones → tres efectos -----
        binding.btnBeep.setOnClickListener(v -> reproducirEfecto(idBeep));
        binding.btnBoing.setOnClickListener(v -> reproducirEfecto(idBoing));
        binding.btnTambor.setOnClickListener(v -> reproducirEfecto(idTambor));

        // ----- NIVEL 2: Play/Pausa -----
        binding.btnPlayPausa.setOnClickListener(v -> alternarMusica());

        // ----- NIVEL 2: volumen de la música (0–100) -----
        binding.seekVolumen.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                volumenMusica = progress;
                actualizarTextoVolumen();
                aplicarVolumenMusica();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) { }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) { }
        });

        // ----- RETO: velocidad de los efectos -----
        // La SeekBar va de 0 a 15 (max=15) → velocidad = 0,5 + progress/10 → de 0,5x a 2,0x
        binding.seekVelocidad.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                velocidad = 0.5f + progress / 10f;
                actualizarTextoVelocidad();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) { }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) { }
        });

        // ----- RETO: interruptor Silencio (afecta a efectos y a música) -----
        binding.switchSilencio.setOnCheckedChangeListener((boton, activado) -> {
            silencio = activado;
            aplicarVolumenMusica();
            Log.d(TAG, "Silencio = " + silencio);
        });

        // Pintamos los textos iniciales
        actualizarTextoVelocidad();
        actualizarTextoVolumen();
    }

    // =====================================================================
    // CICLO DE VIDA (RETO): crear en onStart(), liberar en onStop()
    // =====================================================================
    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart → creo SoundPool y MediaPlayer");
        crearSoundPool();
        crearMusica();
    }

    @Override
    protected void onStop() {
        Log.d(TAG, "onStop → libero SoundPool y MediaPlayer");
        if (musica != null) {
            posicionMusica = musica.getCurrentPosition();   // me guardo dónde iba
            musica.release();
            musica = null;
        }
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
        }
        super.onStop();
    }

    // =====================================================================
    // NIVEL 1 · SoundPool
    // =====================================================================
    private void crearSoundPool() {
        AudioAttributes atributos = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();

        soundPool = new SoundPool.Builder()
                .setMaxStreams(4)               // hasta 4 sonidos a la vez (ver README)
                .setAudioAttributes(atributos)
                .build();

        // La carga es asíncrona: avisa cuando cada efecto está listo
        efectosListos = 0;
        binding.txtEfectos.setText(R.string.efectos_cargando);
        soundPool.setOnLoadCompleteListener((pool, sampleId, status) -> {
            Log.d(TAG, "Efecto " + sampleId + " cargado (status=" + status + ")");
            if (status == 0) efectosListos++;
            binding.txtEfectos.setText(getString(R.string.efectos_listos, efectosListos));
        });

        idBeep = soundPool.load(this, R.raw.efecto_beep, 1);
        idBoing = soundPool.load(this, R.raw.efecto_boing, 1);
        idTambor = soundPool.load(this, R.raw.efecto_tambor, 1);
    }

    private void reproducirEfecto(int idEfecto) {
        if (soundPool == null) return;

        // RETO: con Silencio activado el volumen del efecto es 0
        float volumen = silencio ? 0f : 1f;

        // play(id, volIzq, volDer, prioridad, repeticiones, velocidad)
        // repeticiones: 0 = suena una vez · velocidad: 0.5 – 2.0 (1.0 = normal)
        int stream = soundPool.play(idEfecto, volumen, volumen, 1, 0, velocidad);
        Log.d(TAG, "play efecto " + idEfecto + " a " + velocidad + "x → stream " + stream);
    }

    // =====================================================================
    // NIVEL 2 · MediaPlayer
    // =====================================================================
    private void crearMusica() {
        // create() devuelve el reproductor ya PREPARADO (o null si falla)
        musica = MediaPlayer.create(this, R.raw.pista1);
        if (musica == null) {
            mostrarMusica("error al cargar");
            return;
        }
        musica.setLooping(true);                // música en bucle
        musica.seekTo(posicionMusica);          // continúa donde se quedó
        aplicarVolumenMusica();

        binding.btnPlayPausa.setText(R.string.play);
        mostrarMusica(posicionMusica > 0 ? "en pausa" : "parada");
    }

    private void alternarMusica() {
        if (musica == null) return;

        if (musica.isPlaying()) {
            musica.pause();
            binding.btnPlayPausa.setText(R.string.play);
            mostrarMusica("en pausa");
        } else {
            musica.start();
            binding.btnPlayPausa.setText(R.string.pausa);
            mostrarMusica("sonando");
        }
    }

    /** Volumen real de la música: 0 si hay Silencio; si no, la SeekBar (0–100) pasada a 0.0–1.0. */
    private void aplicarVolumenMusica() {
        if (musica == null) return;
        float v = silencio ? 0f : volumenMusica / 100f;
        musica.setVolume(v, v);     // izquierdo, derecho
    }

    // =====================================================================
    // Textos de la pantalla
    // =====================================================================
    private void mostrarMusica(String estado) {
        binding.txtMusica.setText(getString(R.string.musica_estado, estado));
        Log.d(TAG, "Música › " + estado);
    }

    private void actualizarTextoVolumen() {
        binding.txtVolumen.setText(getString(R.string.volumen_texto, volumenMusica));
    }

    private void actualizarTextoVelocidad() {
        String v = String.format(Locale.getDefault(), "%.1f", velocidad);
        binding.txtVelocidad.setText(getString(R.string.velocidad_texto, v));
    }
}
