package GSILabs.intelligence;

import GSILabs.BModel.Local;
import GSILabs.BModel.Reserva;
import GSILabs.BModel.Review;
import GSILabs.serializable.XMLRepresentable;
import java.io.File;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Hallazgo completo emitido por el Sistema Experto de auditoría antifraude sobre una
 * {@link Review} o una {@link Reserva}. Incluye la puntuación agregada de riesgo,
 * el nivel de severidad, la lista detallada de reglas disparadas y la marca de
 * supervisión humana.
 *
 * <p>Implementa {@link Serializable} para su transmisión por Java RMI y
 * {@link XMLRepresentable} para integrarse en los informes XML del sistema.
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class AuditFinding implements Serializable, XMLRepresentable {

    private static final long serialVersionUID = 1L;

    /** Constante para hallazgos cuyo objeto auditado es una review. */
    public static final String TIPO_REVIEW = "REVIEW";

    /** Constante para hallazgos cuyo objeto auditado es una reserva. */
    public static final String TIPO_RESERVA = "RESERVA";

    /** Tipo de entidad auditada ({@code REVIEW} o {@code RESERVA}). */
    private final String tipoObjetivo;
    /** Review auditada, o {@code null} si corresponde a una reserva. */
    private final Review review;
    /** Reserva auditada, o {@code null} si corresponde a una review. */
    private final Reserva reserva;
    /** Puntuación acumulada de sospecha en {@code [0, 100]}. */
    private final int puntuacionSospecha;
    /** Nivel de severidad calculado por el motor de inferencia. */
    private final AuditAlertLevel nivel;
    /** Lista de evidencias de reglas disparadas. */
    private final List<AuditRuleResult> reglasDisparadas;
    /** Resumen textual de la conclusión del sistema experto. */
    private final String resumenExplicativo;
    /** Indica si un supervisor humano descartó la alerta como falso positivo. */
    private final boolean verificadaLegitima;

    /**
     * Construye un hallazgo de auditoría para una review o reserva.
     *
     * @param tipoObjetivo       Tipo de entidad auditada ({@link #TIPO_REVIEW} o {@link #TIPO_RESERVA}).
     * @param review             Instancia de review auditada, o {@code null} si es una reserva.
     * @param reserva            Instancia de reserva auditada, o {@code null} si es una review.
     * @param puntuacionSospecha Puntuación acumulada de sospecha acotada en {@code [0, 100]}.
     * @param nivel              Nivel de alerta asignado.
     * @param reglasDisparadas   Lista de evidencias de reglas activadas.
     * @param resumenExplicativo Resumen legible de la evaluación del motor de inferencia.
     * @param verificadaLegitima {@code true} si un supervisor humano descartó la alerta como falso positivo.
     */
    public AuditFinding(
            String tipoObjetivo,
            Review review,
            Reserva reserva,
            int puntuacionSospecha,
            AuditAlertLevel nivel,
            List<AuditRuleResult> reglasDisparadas,
            String resumenExplicativo,
            boolean verificadaLegitima) {
        this.tipoObjetivo = tipoObjetivo != null ? tipoObjetivo : TIPO_REVIEW;
        this.review = review;
        this.reserva = reserva;
        this.puntuacionSospecha = Math.max(0, Math.min(100, puntuacionSospecha));
        this.nivel = nivel != null ? nivel : AuditAlertLevel.desdePuntuacion(this.puntuacionSospecha);
        this.reglasDisparadas = reglasDisparadas != null
                ? new ArrayList<>(reglasDisparadas)
                : new ArrayList<>();
        this.resumenExplicativo = resumenExplicativo != null ? resumenExplicativo : "";
        this.verificadaLegitima = verificadaLegitima;
    }

    /**
     * Devuelve el tipo de objetivo auditado ({@code "REVIEW"} o {@code "RESERVA"}).
     *
     * @return Tipo de objetivo.
     */
    public String getTipoObjetivo() {
        return tipoObjetivo;
    }

    /**
     * Devuelve la review auditada si el hallazgo corresponde a una review.
     *
     * @return La {@link Review} asociada, o {@code null} si se trata de una reserva.
     */
    public Review getReview() {
        return review;
    }

    /**
     * Devuelve la reserva auditada si el hallazgo corresponde a una reserva.
     *
     * @return La {@link Reserva} asociada, o {@code null} si se trata de una review.
     */
    public Reserva getReserva() {
        return reserva;
    }

    /**
     * Devuelve la puntuación de sospecha calculada en el rango {@code [0, 100]}.
     *
     * @return Puntuación de sospecha.
     */
    public int getPuntuacionSospecha() {
        return puntuacionSospecha;
    }

    /**
     * Devuelve el nivel de severidad asignado por el motor de inferencia.
     *
     * @return Nivel de alerta.
     */
    public AuditAlertLevel getNivel() {
        return nivel;
    }

    /**
     * Devuelve la lista inmodificable de reglas que se han disparado en este hallazgo.
     *
     * @return Lista de resultados de reglas.
     */
    public List<AuditRuleResult> getReglasDisparadas() {
        return Collections.unmodifiableList(reglasDisparadas);
    }

    /**
     * Devuelve el resumen textual explicativo generado por el motor de inferencia.
     *
     * @return Resumen explicativo.
     */
    public String getResumenExplicativo() {
        return resumenExplicativo;
    }

    /**
     * Indica si el caso ha sido verificado manualmente por un supervisor como legítimo.
     *
     * @return {@code true} si fue marcado como falso positivo.
     */
    public boolean isVerificadaLegitima() {
        return verificadaLegitima;
    }

    /**
     * Devuelve el nick del cliente implicado en el hallazgo.
     *
     * @return Nick del cliente, o {@code "-"} si no está disponible.
     */
    public String getNickCliente() {
        if (review != null && review.getCliente() != null) {
            return review.getCliente().getNick();
        }
        if (reserva != null && reserva.getCliente() != null) {
            return reserva.getCliente().getNick();
        }
        return "-";
    }

    /**
     * Devuelve el nombre del local implicado en el hallazgo.
     *
     * @return Nombre del local, o {@code "-"} si no está disponible.
     */
    public String getNombreLocal() {
        if (review != null && review.getLocal() != null) {
            return review.getLocal().getNombre();
        }
        if (reserva != null && reserva.getLocal() instanceof Local) {
            return ((Local) reserva.getLocal()).getNombre();
        }
        return "-";
    }

    /**
     * Devuelve la fecha relevante del objetivo (fecha de visita o de reserva).
     *
     * @return Cadena con la fecha en formato ISO-8601, o {@code "-"}.
     */
    public String getFechaObjetivo() {
        if (review != null && review.getFechaVisita() != null) {
            return review.getFechaVisita().toString();
        }
        if (reserva != null && reserva.getFecha() != null) {
            return reserva.getFecha().toString();
        }
        return "-";
    }

    @Override
    public String toXML() {
        StringBuilder sb = new StringBuilder();
        sb.append("<hallazgoAuditoria>\n");
        sb.append("    <tipoObjetivo>").append(escapeXML(tipoObjetivo)).append("</tipoObjetivo>\n");
        sb.append("    <cliente>").append(escapeXML(getNickCliente())).append("</cliente>\n");
        sb.append("    <local>").append(escapeXML(getNombreLocal())).append("</local>\n");
        sb.append("    <fecha>").append(escapeXML(getFechaObjetivo())).append("</fecha>\n");
        sb.append("    <puntuacionSospecha>").append(puntuacionSospecha).append("</puntuacionSospecha>\n");
        sb.append("    <nivel>").append(escapeXML(nivel.name())).append("</nivel>\n");
        sb.append("    <verificadaLegitima>").append(verificadaLegitima).append("</verificadaLegitima>\n");
        sb.append("    <resumen>").append(escapeXML(resumenExplicativo)).append("</resumen>\n");
        sb.append("    <reglasDisparadas>\n");
        for (AuditRuleResult rr : reglasDisparadas) {
            sb.append("        <regla>\n");
            sb.append("            <codigo>").append(escapeXML(rr.getCodigoRegla())).append("</codigo>\n");
            sb.append("            <nombre>").append(escapeXML(rr.getNombreRegla())).append("</nombre>\n");
            sb.append("            <puntos>").append(rr.getPuntosRiesgo()).append("</puntos>\n");
            sb.append("            <explicacion>").append(escapeXML(rr.getExplicacion())).append("</explicacion>\n");
            sb.append("        </regla>\n");
        }
        sb.append("    </reglasDisparadas>\n");
        sb.append("</hallazgoAuditoria>");
        return sb.toString();
    }

    @Override
    public boolean saveToXML(File f) {
        if (f == null || (f.exists() && f.isDirectory())) {
            return false;
        }
        try {
            File parent = f.getAbsoluteFile().getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n" + toXML();
            Files.write(f.toPath(), xml.getBytes(StandardCharsets.UTF_8));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public boolean saveToXML(String filePath) {
        if (filePath == null || filePath.trim().isEmpty()) {
            return false;
        }
        return saveToXML(new File(filePath.trim()));
    }

    private static String escapeXML(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
