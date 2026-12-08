package GSILabs.intelligence;

import GSILabs.BModel.Reserva;
import GSILabs.BModel.Review;
import GSILabs.BSystem.BusinessSystem;

/**
 * Contrato extensible para las reglas heurísticas almacenadas en la Base de Conocimiento
 * del Sistema Experto ({@link ExpertAuditEngine}). Permite añadir, sustituir o ajustar
 * criterios de detección sin acoplar la lógica de inferencia (Tema 2.a y Tema 4.a).
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public interface AuditRule {

    /**
     * Devuelve el código identificador único de la regla (p. ej. {@code R01_CUENTA_SINTETICA}).
     *
     * @return Código de la regla.
     */
    String getCodigo();

    /**
     * Devuelve el nombre descriptivo legible de la regla.
     *
     * @return Nombre de la regla.
     */
    String getNombre();

    /**
     * Devuelve el peso máximo de riesgo que puede aportar esta regla.
     *
     * @return Puntos máximos de riesgo.
     */
    int getPesoMaximo();

    /**
     * Evalúa una review dentro del contexto global del {@link BusinessSystem}.
     *
     * @param review Review a auditar.
     * @param bs     Sistema de negocio completo para contrastar evidencias cruzadas.
     * @return Un {@link AuditRuleResult} si la regla se dispara, o {@code null} si no aplica.
     */
    default AuditRuleResult evaluarReview(Review review, BusinessSystem bs) {
        return null;
    }

    /**
     * Evalúa una reserva dentro del contexto global del {@link BusinessSystem}.
     *
     * @param reserva Reserva a auditar.
     * @param bs      Sistema de negocio completo para contrastar conflictos y perfiles.
     * @return Un {@link AuditRuleResult} si la regla se dispara, o {@code null} si no aplica.
     */
    default AuditRuleResult evaluarReserva(Reserva reserva, BusinessSystem bs) {
        return null;
    }
}
