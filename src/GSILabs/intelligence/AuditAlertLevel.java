package GSILabs.intelligence;

import java.io.Serializable;

/**
 * Niveles de alerta asignados por el Sistema Experto de auditoría antifraude
 * ({@link ExpertAuditEngine}) en función de la puntuación de sospecha acumulada
 * en el rango {@code [0, 100]}.
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public enum AuditAlertLevel implements Serializable {

    /** Riesgo bajo: puntuación de sospecha entre 0 y 24 puntos. */
    BAJO("Bajo", 0),

    /** Riesgo moderado: puntuación de sospecha entre 25 y 49 puntos. */
    MODERADO("Moderado", 25),

    /** Riesgo alto: puntuación de sospecha entre 50 y 74 puntos. */
    ALTO("Alto", 50),

    /** Riesgo crítico: puntuación de sospecha igual o superior a 75 puntos. */
    CRITICO("Crítico", 75);

    private final String etiqueta;
    private final int umbralMinimo;

    AuditAlertLevel(String etiqueta, int umbralMinimo) {
        this.etiqueta = etiqueta;
        this.umbralMinimo = umbralMinimo;
    }

    /**
     * Devuelve la etiqueta legible en español del nivel de alerta.
     *
     * @return Etiqueta descriptiva del nivel.
     */
    public String getEtiqueta() {
        return etiqueta;
    }

    /**
     * Devuelve el umbral mínimo de puntuación asociado a este nivel.
     *
     * @return Umbral mínimo en el rango {@code [0, 100]}.
     */
    public int getUmbralMinimo() {
        return umbralMinimo;
    }

    /**
     * Clasifica una puntuación de sospecha numérica en el nivel correspondiente.
     *
     * @param puntuacion Puntuación acumulada de riesgo ({@code 0..100}).
     * @return El {@link AuditAlertLevel} correspondiente.
     */
    public static AuditAlertLevel desdePuntuacion(int puntuacion) {
        if (puntuacion >= CRITICO.umbralMinimo) {
            return CRITICO;
        }
        if (puntuacion >= ALTO.umbralMinimo) {
            return ALTO;
        }
        if (puntuacion >= MODERADO.umbralMinimo) {
            return MODERADO;
        }
        return BAJO;
    }
}
