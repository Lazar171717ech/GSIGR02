package GSILabs.intelligence;

import java.io.Serializable;

/**
 * Corte analítico multidimensional (OLAP) agregado por ciudad y provincia
 * dentro del cuadro de mando de Business Intelligence (Tema 2.b y Tema 4.b).
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class CityOLAPSlice implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Ciudad del corte OLAP. */
    private final String ciudad;
    /** Provincia del corte OLAP. */
    private final String provincia;
    /** Número total de locales en la ciudad. */
    private final int totalLocales;
    /** Conteo de bares en la ciudad. */
    private final int numBares;
    /** Conteo de restaurantes en la ciudad. */
    private final int numRestaurantes;
    /** Conteo de pubs en la ciudad. */
    private final int numPubs;
    /** Total de reviews registradas en la ciudad. */
    private final int totalReviews;
    /** Valoración media limpia en la ciudad. */
    private final float valoracionMedia;
    /** Total de reservas en la ciudad. */
    private final int totalReservas;
    /** Nombre del local líder en reputación de la ciudad. */
    private final String mejorLocalNombre;

    /**
     * Construye un corte analítico OLAP para una ciudad.
     *
     * @param ciudad           Nombre de la ciudad.
     * @param provincia        Nombre de la provincia.
     * @param totalLocales     Número total de locales registrados en la ciudad.
     * @param numBares         Número de bares.
     * @param numRestaurantes  Número de restaurantes.
     * @param numPubs          Número de pubs.
     * @param totalReviews     Número acumulado de reviews en la ciudad.
     * @param valoracionMedia  Valoración media limpia de las reviews de la ciudad.
     * @param totalReservas    Total de reservas registradas en la ciudad.
     * @param mejorLocalNombre Nombre del local mejor valorado de la ciudad.
     */
    public CityOLAPSlice(
            String ciudad,
            String provincia,
            int totalLocales,
            int numBares,
            int numRestaurantes,
            int numPubs,
            int totalReviews,
            float valoracionMedia,
            int totalReservas,
            String mejorLocalNombre) {
        this.ciudad = ciudad != null ? ciudad : "";
        this.provincia = provincia != null ? provincia : "";
        this.totalLocales = totalLocales;
        this.numBares = numBares;
        this.numRestaurantes = numRestaurantes;
        this.numPubs = numPubs;
        this.totalReviews = totalReviews;
        this.valoracionMedia = valoracionMedia;
        this.totalReservas = totalReservas;
        this.mejorLocalNombre = mejorLocalNombre != null ? mejorLocalNombre : "-";
    }

    /**
     * Devuelve el nombre de la ciudad.
     *
     * @return Nombre de la ciudad.
     */
    public String getCiudad() {
        return ciudad;
    }

    /**
     * Devuelve el nombre de la provincia.
     *
     * @return Nombre de la provincia.
     */
    public String getProvincia() {
        return provincia;
    }

    /**
     * Devuelve el total de locales en la ciudad.
     *
     * @return Total de locales.
     */
    public int getTotalLocales() {
        return totalLocales;
    }

    /**
     * Devuelve el número de bares en la ciudad.
     *
     * @return Conteo de bares.
     */
    public int getNumBares() {
        return numBares;
    }

    /**
     * Devuelve el número de restaurantes en la ciudad.
     *
     * @return Conteo de restaurantes.
     */
    public int getNumRestaurantes() {
        return numRestaurantes;
    }

    /**
     * Devuelve el número de pubs en la ciudad.
     *
     * @return Conteo de pubs.
     */
    public int getNumPubs() {
        return numPubs;
    }

    /**
     * Devuelve el número total de reviews en la ciudad.
     *
     * @return Conteo de reviews.
     */
    public int getTotalReviews() {
        return totalReviews;
    }

    /**
     * Devuelve la valoración media limpia en la ciudad.
     *
     * @return Media de valoración.
     */
    public float getValoracionMedia() {
        return valoracionMedia;
    }

    /**
     * Devuelve el total de reservas realizadas en locales de la ciudad.
     *
     * @return Conteo de reservas.
     */
    public int getTotalReservas() {
        return totalReservas;
    }

    /**
     * Devuelve el nombre del local mejor posicionado de la ciudad.
     *
     * @return Nombre del mejor local.
     */
    public String getMejorLocalNombre() {
        return mejorLocalNombre;
    }
}
