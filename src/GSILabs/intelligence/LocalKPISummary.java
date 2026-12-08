package GSILabs.intelligence;

import GSILabs.BModel.Local;
import java.io.Serializable;

/**
 * Resumen de indicadores clave de rendimiento (KPIs) calculados por el módulo
 * de Business Intelligence ({@link BusinessIntelligenceService}) para un {@link Local}.
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class LocalKPISummary implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Local al que corresponden las métricas KPI. */
    private final Local local;
    /** Categoría textual del local. */
    private final String tipoLocal;
    /** Localidad geográfica del local. */
    private final String ciudad;
    /** Provincia geográfica del local. */
    private final String provincia;
    /** Número total de reviews registradas en el local. */
    private final int numReviews;
    /** Número de reviews legítimas (no sospechosas) consideradas en la media limpia. */
    private final int numReviewsLimpias;
    /** Valoración media aritmética bruta. */
    private final float mediaBruta;
    /** Valoración media descontando reviews sospechosas. */
    private final float mediaLimpia;
    /** Reputación ponderada Bayesiana del local. */
    private final float mediaBayesiana;
    /** Porcentaje de reviews contestadas por el dueño. */
    private final float tasaRespuestaDueno;
    /** Total de reservas registradas en el local. */
    private final int numReservas;
    /** Número de alertas antifraude activas sobre el local. */
    private final int alertasFraude;

    /**
     * Construye el resumen analítico de KPIs para un local.
     *
     * @param local              Local analizado.
     * @param tipoLocal          Categoría textual ({@code Bar}, {@code Restaurante}, {@code Pub}, {@code Local}).
     * @param ciudad             Localidad del local.
     * @param provincia          Provincia del local.
     * @param numReviews         Número total de reviews registradas.
     * @param mediaBruta         Valoración media aritmética bruta.
     * @param mediaLimpia        Valoración media descontando reviews sospechosas de fraude.
     * @param mediaBayesiana     Reputación ponderada Bayesiana sobre reviews limpias.
     * @param tasaRespuestaDueno Porcentaje de reviews contestadas por el propietario ({@code 0..100}).
     * @param numReservas        Total de reservas registradas en el local.
     * @param alertasFraude      Número de alertas activas de nivel ALTO/CRÍTICO sobre el local.
     */
    public LocalKPISummary(
            Local local,
            String tipoLocal,
            String ciudad,
            String provincia,
            int numReviews,
            float mediaBruta,
            float mediaLimpia,
            float mediaBayesiana,
            float tasaRespuestaDueno,
            int numReservas,
            int alertasFraude) {
        this(local, tipoLocal, ciudad, provincia, numReviews, numReviews,
                mediaBruta, mediaLimpia, mediaBayesiana, tasaRespuestaDueno, numReservas, alertasFraude);
    }

    /**
     * Construye el resumen analítico de KPIs para un local indicando explícitamente
     * el número de valoraciones limpias (no sospechosas).
     *
     * @param local              Local analizado.
     * @param tipoLocal          Categoría textual ({@code Bar}, {@code Restaurante}, {@code Pub}, {@code Local}).
     * @param ciudad             Localidad del local.
     * @param provincia          Provincia del local.
     * @param numReviews         Número total de reviews registradas.
     * @param numReviewsLimpias  Número de reviews legítimas descontando sospechosas.
     * @param mediaBruta         Valoración media aritmética bruta.
     * @param mediaLimpia        Valoración media descontando reviews sospechosas de fraude.
     * @param mediaBayesiana     Reputación ponderada Bayesiana sobre reviews limpias.
     * @param tasaRespuestaDueno Porcentaje de reviews contestadas por el propietario ({@code 0..100}).
     * @param numReservas        Total de reservas registradas en el local.
     * @param alertasFraude      Número de alertas activas de nivel ALTO/CRÍTICO sobre el local.
     */
    public LocalKPISummary(
            Local local,
            String tipoLocal,
            String ciudad,
            String provincia,
            int numReviews,
            int numReviewsLimpias,
            float mediaBruta,
            float mediaLimpia,
            float mediaBayesiana,
            float tasaRespuestaDueno,
            int numReservas,
            int alertasFraude) {
        this.local = local;
        this.tipoLocal = tipoLocal != null ? tipoLocal : "Local";
        this.ciudad = ciudad != null ? ciudad : "";
        this.provincia = provincia != null ? provincia : "";
        this.numReviews = Math.max(0, numReviews);
        this.numReviewsLimpias = Math.max(0, Math.min(this.numReviews, numReviewsLimpias));
        this.mediaBruta = mediaBruta;
        this.mediaLimpia = mediaLimpia;
        this.mediaBayesiana = mediaBayesiana;
        this.tasaRespuestaDueno = Math.max(0f, Math.min(100f, tasaRespuestaDueno));
        this.numReservas = Math.max(0, numReservas);
        this.alertasFraude = Math.max(0, alertasFraude);
    }

    /**
     * Devuelve el local analizado.
     *
     * @return Instancia del local.
     */
    public Local getLocal() {
        return local;
    }

    /**
     * Devuelve la categoría del local.
     *
     * @return Categoría textual.
     */
    public String getTipoLocal() {
        return tipoLocal;
    }

    /**
     * Devuelve la ciudad en la que se ubica el local.
     *
     * @return Nombre de la ciudad.
     */
    public String getCiudad() {
        return ciudad;
    }

    /**
     * Devuelve la provincia del local.
     *
     * @return Nombre de la provincia.
     */
    public String getProvincia() {
        return provincia;
    }

    /**
     * Devuelve el total de reviews del local.
     *
     * @return Número de reviews.
     */
    public int getNumReviews() {
        return numReviews;
    }

    /**
     * Devuelve el número de reviews legítimas (excluyendo las marcadas como sospechosas).
     *
     * @return Número de reviews limpias.
     */
    public int getNumReviewsLimpias() {
        return numReviewsLimpias;
    }

    /**
     * Devuelve la valoración media bruta (incluyendo todas las reviews).
     *
     * @return Media bruta.
     */
    public float getMediaBruta() {
        return mediaBruta;
    }

    /**
     * Devuelve la valoración media limpia (excluyendo reviews sospechosas).
     *
     * @return Media limpia.
     */
    public float getMediaLimpia() {
        return mediaLimpia;
    }

    /**
     * Devuelve la valoración ponderada Bayesiana del local.
     *
     * @return Media Bayesiana.
     */
    public float getMediaBayesiana() {
        return mediaBayesiana;
    }

    /**
     * Devuelve la tasa de contestación de los propietarios en porcentaje {@code [0, 100]}.
     *
     * @return Porcentaje de reviews contestadas.
     */
    public float getTasaRespuestaDueno() {
        return tasaRespuestaDueno;
    }

    /**
     * Devuelve el número total de reservas asociadas al local.
     *
     * @return Conteo de reservas.
     */
    public int getNumReservas() {
        return numReservas;
    }

    /**
     * Devuelve el número de alertas de fraude activas (ALTO/CRÍTICO) en este local.
     *
     * @return Conteo de alertas activas.
     */
    public int getAlertasFraude() {
        return alertasFraude;
    }
}
