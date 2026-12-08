package GSILabs.intelligence;

import GSILabs.serializable.XMLRepresentable;
import java.io.File;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Registro inmutable de trazabilidad de una decisión humana o evento de auditoría
 * sobre el sistema de información. Responde al requisito teórico de auditabilidad y
 * supervisión humana de los sistemas inteligentes (Tema 4.a).
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class AuditDecisionRecord implements Serializable, XMLRepresentable {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** Fecha y hora en que se registró la decisión. */
    private final LocalDateTime fechaHora;
    /** Identificador del operador o supervisor humano. */
    private final String operador;
    /** Código de acción ejecutada sobre el sistema. */
    private final String accion;
    /** Descripción resumida de la entidad afectada. */
    private final String objetivoDescripcion;
    /** Puntuación de sospecha previa a la intervención. */
    private final int puntuacionPrevia;
    /** Justificación documentada de la decisión. */
    private final String motivo;

    /**
     * Crea un registro inmutable de auditoría.
     *
     * @param fechaHora           Marca temporal del evento (si es {@code null}, se toma el instante actual).
     * @param operador            Identificador del supervisor o componente que ejecutó la acción.
     * @param accion              Tipo de acción ejecutada (p. ej. {@code CONFIRMAR_FRAUDE}, {@code DESCARTAR_FALSO_POSITIVO}).
     * @param objetivoDescripcion Descripción resumida de la entidad afectada.
     * @param puntuacionPrevia    Puntuación de sospecha previa a la intervención.
     * @param motivo              Justificación documentada de la decisión.
     */
    public AuditDecisionRecord(
            LocalDateTime fechaHora,
            String operador,
            String accion,
            String objetivoDescripcion,
            int puntuacionPrevia,
            String motivo) {
        this.fechaHora = fechaHora != null ? fechaHora : LocalDateTime.now();
        this.operador = (operador != null && !operador.trim().isEmpty()) ? operador.trim() : "supervisor";
        this.accion = (accion != null && !accion.trim().isEmpty()) ? accion.trim() : "AUDITORIA";
        this.objetivoDescripcion = objetivoDescripcion != null ? objetivoDescripcion : "";
        this.puntuacionPrevia = Math.max(0, Math.min(100, puntuacionPrevia));
        this.motivo = motivo != null ? motivo.trim() : "";
    }

    /**
     * Devuelve la fecha y hora de la decisión.
     *
     * @return Instante de registro.
     */
    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    /**
     * Devuelve la fecha y hora formateada como texto legible.
     *
     * @return Marca temporal formateada {@code yyyy-MM-dd HH:mm:ss}.
     */
    public String getFechaHoraFormateada() {
        return fechaHora.format(FORMATTER);
    }

    /**
     * Devuelve el operador responsable de la acción.
     *
     * @return Nombre del operador.
     */
    public String getOperador() {
        return operador;
    }

    /**
     * Devuelve el código de acción ejecutada.
     *
     * @return Código de acción.
     */
    public String getAccion() {
        return accion;
    }

    /**
     * Devuelve el resumen de la entidad afectada por la decisión.
     *
     * @return Descripción del objetivo.
     */
    public String getObjetivoDescripcion() {
        return objetivoDescripcion;
    }

    /**
     * Devuelve la puntuación de sospecha que tenía el objetivo antes de resolverse.
     *
     * @return Puntuación previa ({@code 0..100}).
     */
    public int getPuntuacionPrevia() {
        return puntuacionPrevia;
    }

    /**
     * Devuelve la justificación o comentario del supervisor.
     *
     * @return Motivo de la decisión.
     */
    public String getMotivo() {
        return motivo;
    }

    @Override
    public String toXML() {
        StringBuilder sb = new StringBuilder();
        sb.append("<registroAuditoria>\n");
        sb.append("    <fechaHora>").append(escapeXML(getFechaHoraFormateada())).append("</fechaHora>\n");
        sb.append("    <operador>").append(escapeXML(operador)).append("</operador>\n");
        sb.append("    <accion>").append(escapeXML(accion)).append("</accion>\n");
        sb.append("    <objetivo>").append(escapeXML(objetivoDescripcion)).append("</objetivo>\n");
        sb.append("    <puntuacionPrevia>").append(puntuacionPrevia).append("</puntuacionPrevia>\n");
        sb.append("    <motivo>").append(escapeXML(motivo)).append("</motivo>\n");
        sb.append("</registroAuditoria>");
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
