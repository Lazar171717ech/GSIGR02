package GSILabs.intelligence;

import GSILabs.serializable.XMLRepresentable;
import java.io.File;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Instantánea ejecutiva completa (EIS / DSS / BI) del estado analítico del sistema
 * de información. Agrupa en un único objeto transferible por RMI (Tema 2.a y Tema 3.c)
 * los KPIs globales, la distribución de estrellas, el ranking analítico de locales,
 * los cubos OLAP por ciudad y por cohorte de edad, las métricas de calidad de datos
 * y las recomendaciones gerenciales proactivas.
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class BIDashboardSnapshot implements Serializable, XMLRepresentable {

    private static final long serialVersionUID = 1L;

    /** Total de usuarios registrados. */
    private final int totalUsuarios;
    /** Total de clientes registrados. */
    private final int totalClientes;
    /** Total de dueños registrados. */
    private final int totalDuenos;
    /** Total de locales activos. */
    private final int totalLocales;
    /** Total de reviews registradas. */
    private final int totalReviews;
    /** Total de contestaciones de propietarios. */
    private final int totalContestaciones;
    /** Total de reservas registradas. */
    private final int totalReservas;
    /** Valoración media global bruta. */
    private final float valoracionMediaBruta;
    /** Valoración media global descontando alertas de fraude. */
    private final float valoracionMediaLimpia;
    /** Tasa global de respuesta de propietarios (%). */
    private final float tasaRespuestaGlobal;
    /** Índice global de veracidad/calidad de datos (%). */
    private final float indiceVeracidadDatos;
    /** Error cuadrático medio Leave-One-Out del recomendador. */
    private final float rmseRecomendador;
    /** Conteo de alertas activas de nivel ALTO o CRÍTICO. */
    private final int alertasActivas;
    /** Conteo de alertas activas de nivel CRÍTICO. */
    private final int alertasCriticas;
    /** Histograma de frecuencias para puntuaciones de 0 a 5 estrellas. */
    private final int[] distribucionEstrellas;
    /** Mapa ordenado de actividad mensual (yyyy-MM a total de eventos). */
    private final Map<String, Integer> actividadMensual;
    /** Ranking analítico de locales ordenado por reputación Bayesiana. */
    private final List<LocalKPISummary> rankingLocales;
    /** Cortes OLAP agregados por ciudad. */
    private final List<CityOLAPSlice> cuboCiudades;
    /** Cortes OLAP agregados por cohorte de edad. */
    private final List<CohortAnalyticsSlice> cuboCohortes;
    /** Consejos directivos proactivos generados por el motor BI. */
    private final List<String> insightsDirectivos;

    /**
     * Construye una instantánea ejecutiva completa de Business Intelligence.
     *
     * @param totalUsuarios          Total de usuarios registrados.
     * @param totalClientes          Total de clientes registrados.
     * @param totalDuenos            Total de dueños registrados.
     * @param totalLocales           Total de locales activos.
     * @param totalReviews           Total de reviews almacenadas.
     * @param totalContestaciones    Total de contestaciones de propietarios.
     * @param totalReservas          Total de reservas almacenadas.
     * @param valoracionMediaBruta   Valoración media bruta de todas las reviews.
     * @param valoracionMediaLimpia  Valoración media excluyendo reviews sospechosas.
     * @param tasaRespuestaGlobal    Porcentaje global de reviews contestadas ({@code 0..100}).
     * @param indiceVeracidadDatos   Porcentaje de veracidad/limpieza de los datos ({@code 0..100}).
     * @param rmseRecomendador       Error cuadrático medio Leave-One-Out del recomendador.
     * @param alertasActivas         Número de alertas de nivel ALTO o CRÍTICO activas.
     * @param alertasCriticas        Número de alertas de nivel CRÍTICO activas.
     * @param distribucionEstrellas  Array de 6 posiciones con frecuencias para {@code 0..5} estrellas.
     * @param actividadMensual       Mapa ordenado mes ({@code yyyy-MM}) a número de eventos.
     * @param rankingLocales         Ranking analítico de locales ordenado por reputación Bayesiana.
     * @param cuboCiudades           Cortes OLAP agregados por ciudad.
     * @param cuboCohortes           Cortes OLAP agregados por cohorte demográfica de edad.
     * @param insightsDirectivos     Lista de conclusiones y consejos proactivos de negocio.
     */
    public BIDashboardSnapshot(
            int totalUsuarios,
            int totalClientes,
            int totalDuenos,
            int totalLocales,
            int totalReviews,
            int totalContestaciones,
            int totalReservas,
            float valoracionMediaBruta,
            float valoracionMediaLimpia,
            float tasaRespuestaGlobal,
            float indiceVeracidadDatos,
            float rmseRecomendador,
            int alertasActivas,
            int alertasCriticas,
            int[] distribucionEstrellas,
            Map<String, Integer> actividadMensual,
            List<LocalKPISummary> rankingLocales,
            List<CityOLAPSlice> cuboCiudades,
            List<CohortAnalyticsSlice> cuboCohortes,
            List<String> insightsDirectivos) {
        this.totalUsuarios = totalUsuarios;
        this.totalClientes = totalClientes;
        this.totalDuenos = totalDuenos;
        this.totalLocales = totalLocales;
        this.totalReviews = totalReviews;
        this.totalContestaciones = totalContestaciones;
        this.totalReservas = totalReservas;
        this.valoracionMediaBruta = valoracionMediaBruta;
        this.valoracionMediaLimpia = valoracionMediaLimpia;
        this.tasaRespuestaGlobal = Math.max(0f, Math.min(100f, tasaRespuestaGlobal));
        this.indiceVeracidadDatos = Math.max(0f, Math.min(100f, indiceVeracidadDatos));
        this.rmseRecomendador = Math.max(0f, rmseRecomendador);
        this.alertasActivas = alertasActivas;
        this.alertasCriticas = alertasCriticas;
        this.distribucionEstrellas = new int[6];
        if (distribucionEstrellas != null) {
            int len = Math.min(6, distribucionEstrellas.length);
            System.arraycopy(distribucionEstrellas, 0, this.distribucionEstrellas, 0, len);
        }
        this.actividadMensual = actividadMensual != null
                ? new LinkedHashMap<>(actividadMensual)
                : new LinkedHashMap<>();
        this.rankingLocales = rankingLocales != null ? new ArrayList<>(rankingLocales) : new ArrayList<>();
        this.cuboCiudades = cuboCiudades != null ? new ArrayList<>(cuboCiudades) : new ArrayList<>();
        this.cuboCohortes = cuboCohortes != null ? new ArrayList<>(cuboCohortes) : new ArrayList<>();
        this.insightsDirectivos = insightsDirectivos != null ? new ArrayList<>(insightsDirectivos) : new ArrayList<>();
    }

    /**
     * Devuelve el total de usuarios registrados.
     *
     * @return Número de usuarios.
     */
    public int getTotalUsuarios() {
        return totalUsuarios;
    }

    /**
     * Devuelve el total de clientes registrados.
     *
     * @return Número de clientes.
     */
    public int getTotalClientes() {
        return totalClientes;
    }

    /**
     * Devuelve el total de dueños registrados.
     *
     * @return Número de dueños.
     */
    public int getTotalDuenos() {
        return totalDuenos;
    }

    /**
     * Devuelve el total de locales registrados.
     *
     * @return Número de locales.
     */
    public int getTotalLocales() {
        return totalLocales;
    }

    /**
     * Devuelve el total de reviews registradas.
     *
     * @return Número de reviews.
     */
    public int getTotalReviews() {
        return totalReviews;
    }

    /**
     * Devuelve el total de contestaciones registradas.
     *
     * @return Número de contestaciones.
     */
    public int getTotalContestaciones() {
        return totalContestaciones;
    }

    /**
     * Devuelve el total de reservas registradas.
     *
     * @return Número de reservas.
     */
    public int getTotalReservas() {
        return totalReservas;
    }

    /**
     * Devuelve la valoración media global bruta.
     *
     * @return Valoración media bruta.
     */
    public float getValoracionMediaBruta() {
        return valoracionMediaBruta;
    }

    /**
     * Devuelve la valoración media global descontando reviews sospechosas.
     *
     * @return Valoración media limpia.
     */
    public float getValoracionMediaLimpia() {
        return valoracionMediaLimpia;
    }

    /**
     * Devuelve la tasa global de respuesta de propietarios en porcentaje {@code [0, 100]}.
     *
     * @return Porcentaje de reviews contestadas.
     */
    public float getTasaRespuestaGlobal() {
        return tasaRespuestaGlobal;
    }

    /**
     * Devuelve el índice de veracidad/calidad de los datos en porcentaje {@code [0, 100]}.
     *
     * @return Porcentaje de datos limpios frente a anomalías detectadas.
     */
    public float getIndiceVeracidadDatos() {
        return indiceVeracidadDatos;
    }

    /**
     * Devuelve el error cuadrático medio (RMSE) de evaluación offline del recomendador.
     *
     * @return Valor RMSE.
     */
    public float getRmseRecomendador() {
        return rmseRecomendador;
    }

    /**
     * Devuelve el conteo de alertas activas de nivel ALTO o CRÍTICO.
     *
     * @return Número de alertas activas.
     */
    public int getAlertasActivas() {
        return alertasActivas;
    }

    /**
     * Devuelve el conteo de alertas activas de nivel CRÍTICO.
     *
     * @return Número de alertas críticas.
     */
    public int getAlertasCriticas() {
        return alertasCriticas;
    }

    /**
     * Devuelve una copia defensiva del histograma de estrellas ({@code 0..5}).
     *
     * @return Array de 6 enteros con la frecuencia de cada puntuación.
     */
    public int[] getDistribucionEstrellas() {
        int[] copia = new int[6];
        System.arraycopy(distribucionEstrellas, 0, copia, 0, 6);
        return copia;
    }

    /**
     * Devuelve el mapa ordenado de actividad mensual ({@code yyyy-MM -> totalEventos}).
     *
     * @return Mapa inmodificable de actividad mensual.
     */
    public Map<String, Integer> getActividadMensual() {
        return Collections.unmodifiableMap(actividadMensual);
    }

    /**
     * Devuelve la lista ordenada de métricas KPI por local.
     *
     * @return Lista inmodificable de {@link LocalKPISummary}.
     */
    public List<LocalKPISummary> getRankingLocales() {
        return Collections.unmodifiableList(rankingLocales);
    }

    /**
     * Devuelve los cortes OLAP agregados por ciudad.
     *
     * @return Lista inmodificable de {@link CityOLAPSlice}.
     */
    public List<CityOLAPSlice> getCuboCiudades() {
        return Collections.unmodifiableList(cuboCiudades);
    }

    /**
     * Devuelve los cortes OLAP agregados por cohorte de edad.
     *
     * @return Lista inmodificable de {@link CohortAnalyticsSlice}.
     */
    public List<CohortAnalyticsSlice> getCuboCohortes() {
        return Collections.unmodifiableList(cuboCohortes);
    }

    /**
     * Devuelve la lista de recomendaciones estratégicas generadas proactivamente por el motor BI.
     *
     * @return Lista inmodificable de consejos directivos.
     */
    public List<String> getInsightsDirectivos() {
        return Collections.unmodifiableList(insightsDirectivos);
    }

    @Override
    public String toXML() {
        StringBuilder sb = new StringBuilder();
        sb.append("<cuadroMandoBI>\n");
        sb.append("    <kpisGlobales>\n");
        sb.append("        <totalUsuarios>").append(totalUsuarios).append("</totalUsuarios>\n");
        sb.append("        <totalClientes>").append(totalClientes).append("</totalClientes>\n");
        sb.append("        <totalDuenos>").append(totalDuenos).append("</totalDuenos>\n");
        sb.append("        <totalLocales>").append(totalLocales).append("</totalLocales>\n");
        sb.append("        <totalReviews>").append(totalReviews).append("</totalReviews>\n");
        sb.append("        <totalContestaciones>").append(totalContestaciones).append("</totalContestaciones>\n");
        sb.append("        <totalReservas>").append(totalReservas).append("</totalReservas>\n");
        sb.append("        <valoracionMediaBruta>").append(String.format(Locale.US, "%.2f", valoracionMediaBruta)).append("</valoracionMediaBruta>\n");
        sb.append("        <valoracionMediaLimpia>").append(String.format(Locale.US, "%.2f", valoracionMediaLimpia)).append("</valoracionMediaLimpia>\n");
        sb.append("        <tasaRespuestaGlobal>").append(String.format(Locale.US, "%.2f", tasaRespuestaGlobal)).append("</tasaRespuestaGlobal>\n");
        sb.append("        <indiceVeracidadDatos>").append(String.format(Locale.US, "%.2f", indiceVeracidadDatos)).append("</indiceVeracidadDatos>\n");
        sb.append("        <rmseRecomendador>").append(String.format(Locale.US, "%.3f", rmseRecomendador)).append("</rmseRecomendador>\n");
        sb.append("        <alertasActivas>").append(alertasActivas).append("</alertasActivas>\n");
        sb.append("        <alertasCriticas>").append(alertasCriticas).append("</alertasCriticas>\n");
        sb.append("    </kpisGlobales>\n");

        sb.append("    <rankingLocales>\n");
        for (LocalKPISummary kpi : rankingLocales) {
            sb.append("        <localKPI>\n");
            sb.append("            <nombre>").append(escapeXML(kpi.getLocal().getNombre())).append("</nombre>\n");
            sb.append("            <tipo>").append(escapeXML(kpi.getTipoLocal())).append("</tipo>\n");
            sb.append("            <ciudad>").append(escapeXML(kpi.getCiudad())).append("</ciudad>\n");
            sb.append("            <numReviews>").append(kpi.getNumReviews()).append("</numReviews>\n");
            sb.append("            <mediaBruta>").append(String.format(Locale.US, "%.2f", kpi.getMediaBruta())).append("</mediaBruta>\n");
            sb.append("            <mediaLimpia>").append(String.format(Locale.US, "%.2f", kpi.getMediaLimpia())).append("</mediaLimpia>\n");
            sb.append("            <mediaBayesiana>").append(String.format(Locale.US, "%.2f", kpi.getMediaBayesiana())).append("</mediaBayesiana>\n");
            sb.append("            <tasaRespuesta>").append(String.format(Locale.US, "%.1f", kpi.getTasaRespuestaDueno())).append("</tasaRespuesta>\n");
            sb.append("            <numReservas>").append(kpi.getNumReservas()).append("</numReservas>\n");
            sb.append("            <alertasFraude>").append(kpi.getAlertasFraude()).append("</alertasFraude>\n");
            sb.append("        </localKPI>\n");
        }
        sb.append("    </rankingLocales>\n");

        sb.append("    <cuboCiudades>\n");
        for (CityOLAPSlice c : cuboCiudades) {
            sb.append("        <ciudadOLAP>\n");
            sb.append("            <ciudad>").append(escapeXML(c.getCiudad())).append("</ciudad>\n");
            sb.append("            <provincia>").append(escapeXML(c.getProvincia())).append("</provincia>\n");
            sb.append("            <totalLocales>").append(c.getTotalLocales()).append("</totalLocales>\n");
            sb.append("            <totalReviews>").append(c.getTotalReviews()).append("</totalReviews>\n");
            sb.append("            <valoracionMedia>").append(String.format(Locale.US, "%.2f", c.getValoracionMedia())).append("</valoracionMedia>\n");
            sb.append("            <totalReservas>").append(c.getTotalReservas()).append("</totalReservas>\n");
            sb.append("            <mejorLocal>").append(escapeXML(c.getMejorLocalNombre())).append("</mejorLocal>\n");
            sb.append("        </ciudadOLAP>\n");
        }
        sb.append("    </cuboCiudades>\n");

        sb.append("    <insightsDirectivos>\n");
        for (String insight : insightsDirectivos) {
            sb.append("        <insight>").append(escapeXML(insight)).append("</insight>\n");
        }
        sb.append("    </insightsDirectivos>\n");
        sb.append("</cuadroMandoBI>");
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
