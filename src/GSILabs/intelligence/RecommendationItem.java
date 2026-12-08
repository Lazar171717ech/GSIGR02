package GSILabs.intelligence;

import GSILabs.BModel.Local;
import GSILabs.serializable.XMLRepresentable;
import java.io.File;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;

/**
 * Elemento de salida producido por el Sistema de Recomendación Híbrido
 * ({@link RecommendationEngine}). Encapsula el local recomendado, la puntuación
 * estimada en la escala {@code [0, 5]}, el grado de confianza {@code [0, 1]}, la
 * estrategia predominante y una explicación transparente para el usuario final.
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class RecommendationItem implements Serializable, XMLRepresentable {

    private static final long serialVersionUID = 1L;

    /** Local recomendado al cliente. */
    private final Local local;
    /** Puntuación estimada por el motor híbrido en {@code [0, 5]}. */
    private final float puntuacionPredicha;
    /** Nivel de confianza normalizado de la predicción en {@code [0, 1]}. */
    private final float confianza;
    /** Estrategia predominante empleada en la recomendación. */
    private final String estrategiaPrincipal;
    /** Explicación comprensible de los motivos de la recomendación. */
    private final String explicacion;

    /**
     * Construye una recomendación personalizada para un local.
     *
     * @param local               Local recomendado (no nulo).
     * @param puntuacionPredicha  Puntuación estimada en {@code [0.0, 5.0]}.
     * @param confianza           Nivel de confianza de la estimación en {@code [0.0, 1.0]}.
     * @param estrategiaPrincipal Estrategia predominante (p. ej. {@code "Híbrida (Colaborativo + Contenido)"}).
     * @param explicacion         Justificación comprensible de los factores que motivaron la recomendación.
     */
    public RecommendationItem(
            Local local,
            float puntuacionPredicha,
            float confianza,
            String estrategiaPrincipal,
            String explicacion) {
        if (local == null) {
            throw new IllegalArgumentException("El local recomendado no puede ser nulo.");
        }
        this.local = local;
        this.puntuacionPredicha = Math.max(0f, Math.min(5f, puntuacionPredicha));
        this.confianza = Math.max(0f, Math.min(1f, confianza));
        this.estrategiaPrincipal = estrategiaPrincipal != null ? estrategiaPrincipal : "Híbrida";
        this.explicacion = explicacion != null ? explicacion : "";
    }

    /**
     * Devuelve el local recomendado.
     *
     * @return Instancia del local.
     */
    public Local getLocal() {
        return local;
    }

    /**
     * Devuelve la puntuación predicha por el motor en la escala {@code [0, 5]}.
     *
     * @return Puntuación predicha.
     */
    public float getPuntuacionPredicha() {
        return puntuacionPredicha;
    }

    /**
     * Devuelve el nivel de confianza de la recomendación en {@code [0, 1]}.
     *
     * @return Confianza normalizada.
     */
    public float getConfianza() {
        return confianza;
    }

    /**
     * Devuelve la estrategia predominante utilizada para calcular esta predicción.
     *
     * @return Etiqueta de la estrategia.
     */
    public String getEstrategiaPrincipal() {
        return estrategiaPrincipal;
    }

    /**
     * Devuelve la explicación legible que justifica esta recomendación.
     *
     * @return Texto explicativo.
     */
    public String getExplicacion() {
        return explicacion;
    }

    @Override
    public String toXML() {
        StringBuilder sb = new StringBuilder();
        sb.append("<recomendacion>\n");
        sb.append("    <localNombre>").append(escapeXML(local.getNombre())).append("</localNombre>\n");
        if (local.getDireccion() != null) {
            sb.append("    <localidad>").append(escapeXML(local.getDireccion().getLocalidad())).append("</localidad>\n");
        }
        sb.append("    <puntuacionPredicha>")
                .append(String.format(Locale.US, "%.2f", puntuacionPredicha))
                .append("</puntuacionPredicha>\n");
        sb.append("    <confianza>")
                .append(String.format(Locale.US, "%.2f", confianza))
                .append("</confianza>\n");
        sb.append("    <estrategia>").append(escapeXML(estrategiaPrincipal)).append("</estrategia>\n");
        sb.append("    <explicacion>").append(escapeXML(explicacion)).append("</explicacion>\n");
        sb.append("</recomendacion>");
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
