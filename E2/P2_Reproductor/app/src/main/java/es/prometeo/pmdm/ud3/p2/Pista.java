package es.prometeo.pmdm.ud3.p2;

/**
 * Una pista de la lista: el título que se muestra y el recurso de res/raw.
 */
public class Pista {

    private final String titulo;
    private final int resId;      // por ejemplo R.raw.pista1

    public Pista(String titulo, int resId) {
        this.titulo = titulo;
        this.resId = resId;
    }

    public String getTitulo() {
        return titulo;
    }

    public int getResId() {
        return resId;
    }
}
