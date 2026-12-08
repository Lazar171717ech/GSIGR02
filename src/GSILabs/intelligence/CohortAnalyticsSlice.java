package GSILabs.intelligence;

import java.io.Serializable;

/**
 * Corte analítico OLAP por cohorte demográfica de edad de los clientes
 * ({@code 14-24}, {@code 25-39}, {@code 40-59}, {@code 60+}).
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class CohortAnalyticsSlice implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Etiqueta legible de la franja etaria. */
    private final String etiquetaCohorte;
    /** Edad mínima incluida en la cohorte. */
    private final int edadMin;
    /** Edad máxima incluida en la cohorte. */
    private final int edadMax;
    /** Número de clientes pertenecientes a la franja. */
    private final int numClientes;
    /** Número de reviews limpias emitidas por la cohorte. */
    private final int numReviews;
    /** Valoración media otorgada por la cohorte. */
    private final float valoracionMedia;
    /** Categoría de local preferida por la cohorte. */
    private final String categoriaPreferida;

    /**
     * Construye un corte analítico demográfico para una franja de edad.
     *
     * @param etiquetaCohorte    Etiqueta descriptiva de la cohorte.
     * @param edadMin            Edad mínima incluida.
     * @param edadMax            Edad máxima incluida.
     * @param numClientes        Número de clientes pertenecientes a la franja.
     * @param numReviews         Total de reviews emitidas por clientes de la franja.
     * @param valoracionMedia    Valoración media otorgada por esta cohorte.
     * @param categoriaPreferida Tipología de local más valorada/visitada por la cohorte.
     */
    public CohortAnalyticsSlice(
            String etiquetaCohorte,
            int edadMin,
            int edadMax,
            int numClientes,
            int numReviews,
            float valoracionMedia,
            String categoriaPreferida) {
        this.etiquetaCohorte = etiquetaCohorte != null ? etiquetaCohorte : "";
        this.edadMin = edadMin;
        this.edadMax = edadMax;
        this.numClientes = numClientes;
        this.numReviews = numReviews;
        this.valoracionMedia = valoracionMedia;
        this.categoriaPreferida = categoriaPreferida != null ? categoriaPreferida : "-";
    }

    /**
     * Devuelve la etiqueta descriptiva de la cohorte de edad.
     *
     * @return Etiqueta de la cohorte.
     */
    public String getEtiquetaCohorte() {
        return etiquetaCohorte;
    }

    /**
     * Devuelve la edad mínima de la franja.
     *
     * @return Edad mínima.
     */
    public int getEdadMin() {
        return edadMin;
    }

    /**
     * Devuelve la edad máxima de la franja.
     *
     * @return Edad máxima.
     */
    public int getEdadMax() {
        return edadMax;
    }

    /**
     * Devuelve el número de clientes registrados en esta cohorte.
     *
     * @return Número de clientes.
     */
    public int getNumClientes() {
        return numClientes;
    }

    /**
     * Devuelve el número de reviews emitidas por esta cohorte.
     *
     * @return Número de reviews.
     */
    public int getNumReviews() {
        return numReviews;
    }

    /**
     * Devuelve la valoración media emitida por esta cohorte.
     *
     * @return Valoración media.
     */
    public float getValoracionMedia() {
        return valoracionMedia;
    }

    /**
     * Devuelve la categoría de local preferida por esta cohorte.
     *
     * @return Categoría preferida ({@code Bar}, {@code Restaurante}, {@code Pub} o {@code -}).
     */
    public String getCategoriaPreferida() {
        return categoriaPreferida;
    }
}
