package GSILabs.intelligence;

import java.io.Serializable;

/**
 * Evidencia individual generada al dispararse una regla de la base de conocimiento
 * del Sistema Experto ({@link ExpertAuditEngine}). Forma parte de la interfaz de
 * explicación del sistema inteligente.
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class AuditRuleResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Código identificador de la regla disparada. */
    private final String codigoRegla;
    /** Nombre legible de la regla disparada. */
    private final String nombreRegla;
    /** Puntuación de riesgo aportada por la regla. */
    private final int puntosRiesgo;
    /** Explicación detallada en lenguaje natural del disparo. */
    private final String explicacion;

    /**
     * Crea una evidencia de disparo de regla del sistema experto.
     *
     * @param codigoRegla  Identificador único de la regla (p. ej. {@code R01_CUENTA_SINTETICA}).
     * @param nombreRegla  Nombre legible de la regla.
     * @param puntosRiesgo Puntuación de riesgo aportada (valor no negativo).
     * @param explicacion  Explicación detallada en lenguaje natural del motivo del disparo.
     */
    public AuditRuleResult(String codigoRegla, String nombreRegla, int puntosRiesgo, String explicacion) {
        this.codigoRegla = codigoRegla != null ? codigoRegla : "";
        this.nombreRegla = nombreRegla != null ? nombreRegla : "";
        this.puntosRiesgo = Math.max(0, puntosRiesgo);
        this.explicacion = explicacion != null ? explicacion : "";
    }

    /**
     * Devuelve el código identificador de la regla disparada.
     *
     * @return Código de la regla.
     */
    public String getCodigoRegla() {
        return codigoRegla;
    }

    /**
     * Devuelve el nombre legible de la regla disparada.
     *
     * @return Nombre de la regla.
     */
    public String getNombreRegla() {
        return nombreRegla;
    }

    /**
     * Devuelve los puntos de riesgo que aporta esta evidencia.
     *
     * @return Puntos de riesgo aportados.
     */
    public int getPuntosRiesgo() {
        return puntosRiesgo;
    }

    /**
     * Devuelve la explicación humana de por qué se ha activado la regla.
     *
     * @return Texto explicativo de la evidencia.
     */
    public String getExplicacion() {
        return explicacion;
    }

    @Override
    public String toString() {
        return "[" + codigoRegla + " +" + puntosRiesgo + " pts] " + nombreRegla + ": " + explicacion;
    }
}
