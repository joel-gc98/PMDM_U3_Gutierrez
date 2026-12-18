package es.prometeo.pmdm.ud3.p3;

import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.ExoPlayer;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import es.prometeo.pmdm.ud3.p3.databinding.ActivityMainBinding;

/** Reproductor de vídeo E3: lista local/red, subtítulos, errores y restauración. */
@UnstableApi
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "P3";
    private static final String URL_RED = "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny_320x180.mp4";
    private static final String KEY_INDEX = "indice";
    private static final String KEY_POSITION = "posicion";
    private static final String KEY_PLAYING = "reproduciendo";

    private ActivityMainBinding binding;
    private ExoPlayer player;
    private int indice = 0;
    private long posicion = 0L;
    private boolean reproducirAlVolver = true;

    private final Player.Listener escucha = new Player.Listener() {
        @Override
        public void onPlaybackStateChanged(int playbackState) {
            String estado;
            switch (playbackState) {
                case Player.STATE_IDLE: estado = "En espera"; break;
                case Player.STATE_BUFFERING: estado = "Cargando…"; break;
                case Player.STATE_READY: estado = "Listo"; break;
                case Player.STATE_ENDED: estado = "Terminado"; break;
                default: estado = "Desconocido";
            }
            binding.txtEstado.setText(getString(R.string.estado, estado));
            if (playbackState != Player.STATE_IDLE) binding.btnReintentar.setVisibility(View.GONE);
            actualizarNavegacion();
            Log.d(TAG, "Estado: " + estado);
        }

        @Override
        public void onIsPlayingChanged(boolean isPlaying) {
            Log.d(TAG, "¿Reproduciendo?: " + isPlaying);
        }

        @Override
        public void onMediaItemTransition(@Nullable MediaItem mediaItem, int reason) {
            if (mediaItem != null && mediaItem.mediaMetadata.title != null) {
                binding.txtTitulo.setText(mediaItem.mediaMetadata.title);
            }
            actualizarNavegacion();
        }

        @Override
        public void onPlayerError(@NonNull PlaybackException error) {
            binding.txtEstado.setText(getString(R.string.error, mensajeError(error)));
            binding.btnReintentar.setVisibility(View.VISIBLE);
            Log.e(TAG, "Error de reproducción: " + error.getErrorCodeName(), error);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (savedInstanceState != null) {
            indice = savedInstanceState.getInt(KEY_INDEX, 0);
            posicion = savedInstanceState.getLong(KEY_POSITION, 0L);
            reproducirAlVolver = savedInstanceState.getBoolean(KEY_PLAYING, true);
        }

        binding.btnLocal.setOnClickListener(v -> seleccionarVideo(0));
        binding.btnRed.setOnClickListener(v -> seleccionarVideo(1));
        binding.btnAnterior.setOnClickListener(v -> {
            if (player != null) player.seekToPreviousMediaItem();
        });
        binding.btnSiguiente.setOnClickListener(v -> {
            if (player != null) player.seekToNextMediaItem();
        });
        binding.btnReintentar.setOnClickListener(v -> reintentar());
        binding.btnReintentar.setVisibility(View.GONE);
    }

    @Override
    protected void onStart() {
        super.onStart();
        iniciarReproductor();
    }

    @Override
    protected void onStop() {
        guardarPosicion();
        liberarReproductor();
        super.onStop();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        guardarPosicion();
        outState.putInt(KEY_INDEX, indice);
        outState.putLong(KEY_POSITION, posicion);
        outState.putBoolean(KEY_PLAYING, reproducirAlVolver);
        super.onSaveInstanceState(outState);
    }

    private MediaItem crearVideoLocal() {
        String uriVideo = "android.resource://" + getPackageName() + "/" + R.raw.video_prueba;
        String uriSubtitulos = "android.resource://" + getPackageName() + "/" + R.raw.subtitulos;
        MediaItem.SubtitleConfiguration subs = new MediaItem.SubtitleConfiguration.Builder(android.net.Uri.parse(uriSubtitulos))
                .setMimeType(MimeTypes.TEXT_VTT)
                .setLanguage("es")
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build();

        return new MediaItem.Builder()
                .setUri(uriVideo)
                .setMediaMetadata(new MediaMetadata.Builder().setTitle("Vídeo local · res/raw").build())
                .setSubtitleConfigurations(Collections.singletonList(subs))
                .build();
    }

    private MediaItem crearVideoRed() {
        return new MediaItem.Builder()
                .setUri(URL_RED)
                .setMediaMetadata(new MediaMetadata.Builder().setTitle("Vídeo en red · Big Buck Bunny").build())
                .build();
    }

    private void iniciarReproductor() {
        List<MediaItem> videos = Arrays.asList(crearVideoLocal(), crearVideoRed());
        player = new ExoPlayer.Builder(this).build();
        binding.playerView.setPlayer(player);
        player.addListener(escucha);
        int indiceSeguro = Math.max(0, Math.min(indice, videos.size() - 1));
        player.setMediaItems(videos, indiceSeguro, Math.max(0L, posicion));
        player.setPlayWhenReady(reproducirAlVolver);
        player.prepare();
        binding.txtTitulo.setText(videos.get(indiceSeguro).mediaMetadata.title);
        binding.btnReintentar.setVisibility(View.GONE);
        actualizarNavegacion();
    }

    private void seleccionarVideo(int nuevoIndice) {
        if (player == null) return;
        player.seekTo(nuevoIndice, 0L);
        player.play();
    }

    private void reintentar() {
        if (player == null) return;
        long posicionActual = Math.max(0L, player.getCurrentPosition());
        player.seekTo(player.getCurrentMediaItemIndex(), posicionActual);
        player.prepare();
        player.play();
        binding.btnReintentar.setVisibility(View.GONE);
        Log.d(TAG, "Reintento solicitado");
    }

    private String mensajeError(PlaybackException error) {
        switch (error.errorCode) {
            case PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED:
            case PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT:
                return "No hay conexión a Internet. Comprueba la red y pulsa Reintentar.";
            case PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS:
                return "El servidor no ha podido entregar el vídeo (HTTP).";
            case PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND:
                return "No se encuentra el archivo de vídeo.";
            case PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED:
            case PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED:
                return "El archivo de vídeo está dañado o tiene un formato no válido.";
            case PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED:
                return "Este dispositivo no admite el formato del vídeo.";
            default:
                return "No se ha podido reproducir el vídeo (" + error.getErrorCodeName() + ").";
        }
    }

    private void actualizarNavegacion() {
        if (player == null) return;
        binding.btnAnterior.setEnabled(player.hasPreviousMediaItem());
        binding.btnSiguiente.setEnabled(player.hasNextMediaItem());
    }

    private void guardarPosicion() {
        if (player != null) {
            indice = Math.max(0, player.getCurrentMediaItemIndex());
            posicion = Math.max(0L, player.getCurrentPosition());
            reproducirAlVolver = player.getPlayWhenReady();
        }
    }

    private void liberarReproductor() {
        if (player != null) {
            player.removeListener(escucha);
            player.release();
            player = null;
        }
        binding.playerView.setPlayer(null);
    }
}
