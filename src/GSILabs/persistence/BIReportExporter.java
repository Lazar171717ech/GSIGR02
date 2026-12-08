package GSILabs.persistence;

import GSILabs.intelligence.AuditAlertLevel;
import GSILabs.intelligence.AuditDecisionRecord;
import GSILabs.intelligence.AuditFinding;
import GSILabs.intelligence.BIDashboardSnapshot;
import GSILabs.intelligence.CityOLAPSlice;
import GSILabs.intelligence.CohortAnalyticsSlice;
import GSILabs.intelligence.LocalKPISummary;
import java.awt.Color;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.jopendocument.dom.spreadsheet.MutableCell;
import org.jopendocument.dom.spreadsheet.Sheet;
import org.jopendocument.dom.spreadsheet.SpreadSheet;

/**
 * Exportador ejecutivo multi-formato del módulo de Business Intelligence y Auditoría
 * (Tema 2.b y Tema 3.b).
 *
 * <p>Permite generar informes interoperables en cuatro formatos estándar sin añadir
 * dependencias externas nuevas (reutilizando {@code jOpenDocument-1.5.jar} para ODS):
 * <ul>
 *   <li><b>ODS</b>: libro multi-pestaña con formato condicional por color de estado.</li>
 *   <li><b>JSON</b>: documento estructurado RFC 8259 listo para APIs/servicios web.</li>
 *   <li><b>CSV</b>: tabla analítica RFC 4180 para herramientas estadísticas (R/SPSS/Calc).</li>
 *   <li><b>XML</b>: informe completo bien formado compatible con {@code XMLRepresentable}.</li>
 * </ul>
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public final class BIReportExporter {

    private static final Color COLOR_HEADER = new Color(215, 228, 245);
    private static final Color COLOR_OK = new Color(214, 245, 223);
    private static final Color COLOR_WARN = new Color(255, 243, 205);
    private static final Color COLOR_ALERT = new Color(252, 218, 218);

    private BIReportExporter() {
    }

    /**
     * Exporta el cuadro de mando BI y los hallazgos del Sistema Experto a un fichero
     * de hoja de cálculo OpenDocument ({@code .ods}) con 4 hojas estilizadas:
     * {@code Resumen_KPIs}, {@code Ranking_Locales}, {@code OLAP_Ciudades_Edades}
     * y {@code Auditoria_Fraude}.
     *
     * @param snapshot Instantánea de Business Intelligence a exportar.
     * @param findings Lista de hallazgos del Sistema Experto (puede ser {@code null}).
     * @param destino  Fichero {@code .ods} de salida (se crean directorios padre si faltan).
     * @return {@code true} si el fichero se generó correctamente; {@code false} en caso de error.
     */
    public static boolean exportToODS(
            BIDashboardSnapshot snapshot,
            List<AuditFinding> findings,
            File destino) {
        if (snapshot == null || destino == null || (destino.exists() && destino.isDirectory())) {
            return false;
        }
        List<AuditFinding> listaFindings = findings != null ? findings : Collections.emptyList();
        try {
            asegurarDirectorioPadre(destino);

            int filasMax = Math.max(25, Math.max(
                    snapshot.getRankingLocales().size() + 5,
                    Math.max(
                            snapshot.getCuboCiudades().size() + snapshot.getCuboCohortes().size() + 10,
                            listaFindings.size() + 5)));
            SpreadSheet doc = SpreadSheet.create(4, 12, filasMax);

            // Hoja 1: Resumen Ejecutivo KPIs + Insights
            Sheet sKpis = doc.getSheet(0);
            sKpis.setName("Resumen_KPIs");
            escribirCabeceraODS(sKpis, 0, new String[]{"INDICADOR EJECUTIVO (KPI)", "VALOR", "INTERPRETACIÓN"});
            Object[][] kpiRows = {
                {"Total Usuarios Registrados", snapshot.getTotalUsuarios(),
                    snapshot.getTotalClientes() + " clientes / " + snapshot.getTotalDuenos() + " dueños"},
                {"Total Locales Activos", snapshot.getTotalLocales(), "Bares, Restaurantes y Pubs"},
                {"Total Reviews", snapshot.getTotalReviews(), snapshot.getTotalContestaciones() + " contestadas"},
                {"Total Reservas", snapshot.getTotalReservas(), "Reservas vigentes e históricas"},
                {"Valoración Media Bruta", redondear2(snapshot.getValoracionMediaBruta()), "Escala 0.00 - 5.00"},
                {"Valoración Media Limpia (sin fraude)", redondear2(snapshot.getValoracionMediaLimpia()),
                    "Descontando alertas ALTO/CRÍTICO"},
                {"Tasa de Respuesta de Dueños (%)", redondear1(snapshot.getTasaRespuestaGlobal()),
                    "Porcentaje de reviews respondidas"},
                {"Índice de Veracidad de Datos (%)", redondear1(snapshot.getIndiceVeracidadDatos()),
                    "Calidad del dato según Sistema Experto"},
                {"Alertas Antifraude Activas", snapshot.getAlertasActivas(),
                    snapshot.getAlertasCriticas() + " de severidad CRÍTICA"},
                {"Precisión Recomendador (RMSE LOO)", redondear3(snapshot.getRmseRecomendador()),
                    "Validación cruzada Leave-One-Out"}
            };
            int row = 1;
            for (Object[] fila : kpiRows) {
                sKpis.ensureRowCount(row + 1);
                sKpis.setValueAt(fila[0], 0, row);
                sKpis.setValueAt(fila[1], 1, row);
                sKpis.setValueAt(fila[2], 2, row);
                row++;
            }
            // Formato condicional en veracidad y alertas
            pintarCelda(sKpis, 1, 8,
                    snapshot.getIndiceVeracidadDatos() >= 85f ? COLOR_OK
                            : (snapshot.getIndiceVeracidadDatos() >= 65f ? COLOR_WARN : COLOR_ALERT));
            pintarCelda(sKpis, 1, 9, snapshot.getAlertasActivas() == 0 ? COLOR_OK : COLOR_ALERT);

            row += 2;
            escribirCabeceraODS(sKpis, row, new String[]{"CONSEJOS PROACTIVOS DE BUSINESS INTELLIGENCE"});
            row++;
            for (String insight : snapshot.getInsightsDirectivos()) {
                sKpis.ensureRowCount(row + 1);
                sKpis.setValueAt(insight, 0, row);
                row++;
            }

            // Hoja 2: Ranking Analítico de Locales con formato condicional
            Sheet sRank = doc.getSheet(1);
            sRank.setName("Ranking_Locales");
            escribirCabeceraODS(sRank, 0, new String[]{
                "POS", "LOCAL", "TIPO", "CIUDAD", "REVIEWS", "MEDIA BRUTA",
                "MEDIA LIMPIA", "BAYESIANA", "RESPUESTA (%)", "RESERVAS", "ALERTAS FRAUDE"
            });
            int rRank = 1;
            for (LocalKPISummary k : snapshot.getRankingLocales()) {
                sRank.ensureRowCount(rRank + 1);
                sRank.setValueAt(rRank, 0, rRank);
                sRank.setValueAt(k.getLocal().getNombre(), 1, rRank);
                sRank.setValueAt(k.getTipoLocal(), 2, rRank);
                sRank.setValueAt(k.getCiudad(), 3, rRank);
                sRank.setValueAt(k.getNumReviews(), 4, rRank);
                sRank.setValueAt(redondear2(k.getMediaBruta()), 5, rRank);
                sRank.setValueAt(redondear2(k.getMediaLimpia()), 6, rRank);
                sRank.setValueAt(redondear2(k.getMediaBayesiana()), 7, rRank);
                sRank.setValueAt(redondear1(k.getTasaRespuestaDueno()), 8, rRank);
                sRank.setValueAt(k.getNumReservas(), 9, rRank);
                sRank.setValueAt(k.getAlertasFraude(), 10, rRank);

                if (k.getAlertasFraude() > 0) {
                    pintarCelda(sRank, 10, rRank, COLOR_ALERT);
                } else {
                    pintarCelda(sRank, 10, rRank, COLOR_OK);
                }
                if (k.getMediaBayesiana() >= 4.0f) {
                    pintarCelda(sRank, 7, rRank, COLOR_OK);
                } else if (k.getMediaBayesiana() > 0f && k.getMediaBayesiana() < 2.8f) {
                    pintarCelda(sRank, 7, rRank, COLOR_ALERT);
                } else if (k.getMediaBayesiana() > 0f) {
                    pintarCelda(sRank, 7, rRank, COLOR_WARN);
                }
                rRank++;
            }

            // Hoja 3: Cubo OLAP por Ciudad y por Cohorte de Edad
            Sheet sOlap = doc.getSheet(2);
            sOlap.setName("OLAP_Ciudades_Edades");
            escribirCabeceraODS(sOlap, 0, new String[]{
                "CIUDAD", "PROVINCIA", "LOCALES", "BARES", "RESTAURANTES",
                "PUBS", "REVIEWS", "MEDIA LIMPIA", "RESERVAS", "MEJOR LOCAL"
            });
            int rOlap = 1;
            for (CityOLAPSlice c : snapshot.getCuboCiudades()) {
                sOlap.ensureRowCount(rOlap + 1);
                sOlap.setValueAt(c.getCiudad(), 0, rOlap);
                sOlap.setValueAt(c.getProvincia(), 1, rOlap);
                sOlap.setValueAt(c.getTotalLocales(), 2, rOlap);
                sOlap.setValueAt(c.getNumBares(), 3, rOlap);
                sOlap.setValueAt(c.getNumRestaurantes(), 4, rOlap);
                sOlap.setValueAt(c.getNumPubs(), 5, rOlap);
                sOlap.setValueAt(c.getTotalReviews(), 6, rOlap);
                sOlap.setValueAt(redondear2(c.getValoracionMedia()), 7, rOlap);
                sOlap.setValueAt(c.getTotalReservas(), 8, rOlap);
                sOlap.setValueAt(c.getMejorLocalNombre(), 9, rOlap);
                rOlap++;
            }

            rOlap += 2;
            escribirCabeceraODS(sOlap, rOlap, new String[]{
                "COHORTE EDAD", "CLIENTES", "REVIEWS LIMPIAS", "MEDIA OTORGADA", "CATEGORÍA PREFERIDA"
            });
            rOlap++;
            for (CohortAnalyticsSlice coh : snapshot.getCuboCohortes()) {
                sOlap.ensureRowCount(rOlap + 1);
                sOlap.setValueAt(coh.getEtiquetaCohorte(), 0, rOlap);
                sOlap.setValueAt(coh.getNumClientes(), 1, rOlap);
                sOlap.setValueAt(coh.getNumReviews(), 2, rOlap);
                sOlap.setValueAt(redondear2(coh.getValoracionMedia()), 3, rOlap);
                sOlap.setValueAt(coh.getCategoriaPreferida(), 4, rOlap);
                rOlap++;
            }

            // Hoja 4: Auditoría del Sistema Experto Antifraude
            Sheet sAud = doc.getSheet(3);
            sAud.setName("Auditoria_Fraude");
            escribirCabeceraODS(sAud, 0, new String[]{
                "TIPO", "CLIENTE", "LOCAL", "FECHA", "SCORE (0-100)", "NIVEL", "VERIFICADA", "EXPLICACIÓN"
            });
            int rAud = 1;
            for (AuditFinding f : listaFindings) {
                sAud.ensureRowCount(rAud + 1);
                sAud.setValueAt(f.getTipoObjetivo(), 0, rAud);
                sAud.setValueAt(f.getNickCliente(), 1, rAud);
                sAud.setValueAt(f.getNombreLocal(), 2, rAud);
                sAud.setValueAt(f.getFechaObjetivo(), 3, rAud);
                sAud.setValueAt(f.getPuntuacionSospecha(), 4, rAud);
                sAud.setValueAt(f.getNivel().getEtiqueta(), 5, rAud);
                sAud.setValueAt(f.isVerificadaLegitima() ? "SI" : "NO", 6, rAud);
                sAud.setValueAt(f.getResumenExplicativo(), 7, rAud);
                if (f.getNivel() == AuditAlertLevel.CRITICO || f.getNivel() == AuditAlertLevel.ALTO) {
                    pintarCelda(sAud, 5, rAud, COLOR_ALERT);
                } else if (f.getNivel() == AuditAlertLevel.MODERADO) {
                    pintarCelda(sAud, 5, rAud, COLOR_WARN);
                } else {
                    pintarCelda(sAud, 5, rAud, COLOR_OK);
                }
                rAud++;
            }

            doc.saveAs(destino);
            return destino.isFile();
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Exporta el cuadro de mando BI y las alertas activas del Sistema Experto a un
     * documento JSON estándar (RFC 8259) codificado en UTF-8.
     *
     * @param snapshot Instantánea de Business Intelligence.
     * @param findings Lista de hallazgos del Sistema Experto (puede ser {@code null}).
     * @param destino  Fichero {@code .json} de salida.
     * @return {@code true} si el fichero se guardó correctamente; {@code false} en caso contrario.
     */
    public static boolean exportToJSON(
            BIDashboardSnapshot snapshot,
            List<AuditFinding> findings,
            File destino) {
        if (snapshot == null || destino == null || (destino.exists() && destino.isDirectory())) {
            return false;
        }
        List<AuditFinding> listaFindings = findings != null ? findings : Collections.emptyList();
        try {
            asegurarDirectorioPadre(destino);
            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  \"sistema\": \"GSIGR02 — Panel BI, Recomendación y Auditoría\",\n");
            sb.append("  \"kpisGlobales\": {\n");
            sb.append("    \"totalUsuarios\": ").append(snapshot.getTotalUsuarios()).append(",\n");
            sb.append("    \"totalClientes\": ").append(snapshot.getTotalClientes()).append(",\n");
            sb.append("    \"totalDuenos\": ").append(snapshot.getTotalDuenos()).append(",\n");
            sb.append("    \"totalLocales\": ").append(snapshot.getTotalLocales()).append(",\n");
            sb.append("    \"totalReviews\": ").append(snapshot.getTotalReviews()).append(",\n");
            sb.append("    \"totalContestaciones\": ").append(snapshot.getTotalContestaciones()).append(",\n");
            sb.append("    \"totalReservas\": ").append(snapshot.getTotalReservas()).append(",\n");
            sb.append("    \"valoracionMediaBruta\": ").append(String.format(Locale.US, "%.2f", snapshot.getValoracionMediaBruta())).append(",\n");
            sb.append("    \"valoracionMediaLimpia\": ").append(String.format(Locale.US, "%.2f", snapshot.getValoracionMediaLimpia())).append(",\n");
            sb.append("    \"tasaRespuestaGlobal\": ").append(String.format(Locale.US, "%.2f", snapshot.getTasaRespuestaGlobal())).append(",\n");
            sb.append("    \"indiceVeracidadDatos\": ").append(String.format(Locale.US, "%.2f", snapshot.getIndiceVeracidadDatos())).append(",\n");
            sb.append("    \"rmseRecomendador\": ").append(String.format(Locale.US, "%.3f", snapshot.getRmseRecomendador())).append(",\n");
            sb.append("    \"alertasActivas\": ").append(snapshot.getAlertasActivas()).append(",\n");
            sb.append("    \"alertasCriticas\": ").append(snapshot.getAlertasCriticas()).append("\n");
            sb.append("  },\n");

            sb.append("  \"rankingLocales\": [\n");
            List<LocalKPISummary> ranking = snapshot.getRankingLocales();
            for (int i = 0; i < ranking.size(); i++) {
                LocalKPISummary k = ranking.get(i);
                sb.append("    {\n");
                sb.append("      \"nombre\": ").append(jsonString(k.getLocal().getNombre())).append(",\n");
                sb.append("      \"tipo\": ").append(jsonString(k.getTipoLocal())).append(",\n");
                sb.append("      \"ciudad\": ").append(jsonString(k.getCiudad())).append(",\n");
                sb.append("      \"numReviews\": ").append(k.getNumReviews()).append(",\n");
                sb.append("      \"mediaBruta\": ").append(String.format(Locale.US, "%.2f", k.getMediaBruta())).append(",\n");
                sb.append("      \"mediaLimpia\": ").append(String.format(Locale.US, "%.2f", k.getMediaLimpia())).append(",\n");
                sb.append("      \"mediaBayesiana\": ").append(String.format(Locale.US, "%.2f", k.getMediaBayesiana())).append(",\n");
                sb.append("      \"tasaRespuestaDueno\": ").append(String.format(Locale.US, "%.1f", k.getTasaRespuestaDueno())).append(",\n");
                sb.append("      \"numReservas\": ").append(k.getNumReservas()).append(",\n");
                sb.append("      \"alertasFraude\": ").append(k.getAlertasFraude()).append("\n");
                sb.append("    }").append(i < ranking.size() - 1 ? ",\n" : "\n");
            }
            sb.append("  ],\n");

            sb.append("  \"cuboCiudades\": [\n");
            List<CityOLAPSlice> ciudades = snapshot.getCuboCiudades();
            for (int i = 0; i < ciudades.size(); i++) {
                CityOLAPSlice c = ciudades.get(i);
                sb.append("    {\n");
                sb.append("      \"ciudad\": ").append(jsonString(c.getCiudad())).append(",\n");
                sb.append("      \"provincia\": ").append(jsonString(c.getProvincia())).append(",\n");
                sb.append("      \"totalLocales\": ").append(c.getTotalLocales()).append(",\n");
                sb.append("      \"totalReviews\": ").append(c.getTotalReviews()).append(",\n");
                sb.append("      \"valoracionMedia\": ").append(String.format(Locale.US, "%.2f", c.getValoracionMedia())).append(",\n");
                sb.append("      \"totalReservas\": ").append(c.getTotalReservas()).append(",\n");
                sb.append("      \"mejorLocal\": ").append(jsonString(c.getMejorLocalNombre())).append("\n");
                sb.append("    }").append(i < ciudades.size() - 1 ? ",\n" : "\n");
            }
            sb.append("  ],\n");

            sb.append("  \"cuboCohortes\": [\n");
            List<CohortAnalyticsSlice> cohortes = snapshot.getCuboCohortes();
            for (int i = 0; i < cohortes.size(); i++) {
                CohortAnalyticsSlice coh = cohortes.get(i);
                sb.append("    {\n");
                sb.append("      \"etiquetaCohorte\": ").append(jsonString(coh.getEtiquetaCohorte())).append(",\n");
                sb.append("      \"edadMinima\": ").append(coh.getEdadMin()).append(",\n");
                sb.append("      \"edadMaxima\": ").append(coh.getEdadMax()).append(",\n");
                sb.append("      \"numClientes\": ").append(coh.getNumClientes()).append(",\n");
                sb.append("      \"numReviews\": ").append(coh.getNumReviews()).append(",\n");
                sb.append("      \"valoracionMedia\": ").append(String.format(Locale.US, "%.2f", coh.getValoracionMedia())).append(",\n");
                sb.append("      \"categoriaPreferida\": ").append(jsonString(coh.getCategoriaPreferida())).append("\n");
                sb.append("    }").append(i < cohortes.size() - 1 ? ",\n" : "\n");
            }
            sb.append("  ],\n");

            sb.append("  \"hallazgosAuditoria\": [\n");
            for (int i = 0; i < listaFindings.size(); i++) {
                AuditFinding f = listaFindings.get(i);
                sb.append("    {\n");
                sb.append("      \"tipo\": ").append(jsonString(f.getTipoObjetivo())).append(",\n");
                sb.append("      \"cliente\": ").append(jsonString(f.getNickCliente())).append(",\n");
                sb.append("      \"local\": ").append(jsonString(f.getNombreLocal())).append(",\n");
                sb.append("      \"fecha\": ").append(jsonString(f.getFechaObjetivo())).append(",\n");
                sb.append("      \"puntuacionSospecha\": ").append(f.getPuntuacionSospecha()).append(",\n");
                sb.append("      \"nivel\": ").append(jsonString(f.getNivel().name())).append(",\n");
                sb.append("      \"resumen\": ").append(jsonString(f.getResumenExplicativo())).append("\n");
                sb.append("    }").append(i < listaFindings.size() - 1 ? ",\n" : "\n");
            }
            sb.append("  ],\n");

            sb.append("  \"insightsDirectivos\": [\n");
            List<String> insights = snapshot.getInsightsDirectivos();
            for (int i = 0; i < insights.size(); i++) {
                sb.append("    ").append(jsonString(insights.get(i)))
                        .append(i < insights.size() - 1 ? ",\n" : "\n");
            }
            sb.append("  ]\n");
            sb.append("}\n");

            Files.write(destino.toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Exporta el ranking analítico de locales en formato tabular CSV (RFC 4180, UTF-8).
     *
     * @param snapshot Instantánea de Business Intelligence.
     * @param destino  Fichero {@code .csv} de salida.
     * @return {@code true} si la escritura tuvo éxito; {@code false} en caso contrario.
     */
    public static boolean exportToCSV(BIDashboardSnapshot snapshot, File destino) {
        if (snapshot == null || destino == null || (destino.exists() && destino.isDirectory())) {
            return false;
        }
        try {
            asegurarDirectorioPadre(destino);
            StringBuilder sb = new StringBuilder();
            sb.append("Posicion,Local,Tipo,Ciudad,Provincia,Reviews,MediaBruta,MediaLimpia,MediaBayesiana,TasaRespuestaPct,Reservas,AlertasFraude\n");
            int pos = 1;
            for (LocalKPISummary k : snapshot.getRankingLocales()) {
                sb.append(pos++).append(',')
                        .append(csvEscape(k.getLocal().getNombre())).append(',')
                        .append(csvEscape(k.getTipoLocal())).append(',')
                        .append(csvEscape(k.getCiudad())).append(',')
                        .append(csvEscape(k.getProvincia())).append(',')
                        .append(k.getNumReviews()).append(',')
                        .append(String.format(Locale.US, "%.2f", k.getMediaBruta())).append(',')
                        .append(String.format(Locale.US, "%.2f", k.getMediaLimpia())).append(',')
                        .append(String.format(Locale.US, "%.2f", k.getMediaBayesiana())).append(',')
                        .append(String.format(Locale.US, "%.1f", k.getTasaRespuestaDueno())).append(',')
                        .append(k.getNumReservas()).append(',')
                        .append(k.getAlertasFraude()).append('\n');
            }
            Files.write(destino.toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Exporta un informe integral XML ({@code <gsiIntelligenceReport>}) combinando
     * el cuadro de mando BI, los hallazgos del Sistema Experto y el historial de decisiones
     * humanas mediante sus implementaciones de {@code XMLRepresentable}.
     *
     * @param snapshot Instantánea de Business Intelligence.
     * @param findings Lista de hallazgos de auditoría (puede ser {@code null}).
     * @param log      Historial de decisiones humanas (puede ser {@code null}).
     * @param destino  Fichero {@code .xml} de salida.
     * @return {@code true} si el XML se escribió correctamente; {@code false} en caso contrario.
     */
    public static boolean exportToXML(
            BIDashboardSnapshot snapshot,
            List<AuditFinding> findings,
            List<AuditDecisionRecord> log,
            File destino) {
        if (snapshot == null || destino == null || (destino.exists() && destino.isDirectory())) {
            return false;
        }
        List<AuditFinding> listaFindings = findings != null ? findings : Collections.emptyList();
        List<AuditDecisionRecord> listaLog = log != null ? log : Collections.emptyList();
        try {
            asegurarDirectorioPadre(destino);
            StringBuilder sb = new StringBuilder();
            sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            sb.append("<gsiIntelligenceReport>\n");
            sb.append(indentar(snapshot.toXML(), 4));
            sb.append("    <hallazgos>\n");
            for (AuditFinding f : listaFindings) {
                sb.append(indentar(f.toXML(), 8));
            }
            sb.append("    </hallazgos>\n");
            sb.append("    <historialAuditoria>\n");
            for (AuditDecisionRecord rec : listaLog) {
                sb.append(indentar(rec.toXML(), 8));
            }
            sb.append("    </historialAuditoria>\n");
            sb.append("</gsiIntelligenceReport>\n");
            Files.write(destino.toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static void asegurarDirectorioPadre(File f) {
        File parent = f.getAbsoluteFile().getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
    }

    private static void escribirCabeceraODS(Sheet hoja, int fila, String[] titulos) {
        hoja.ensureRowCount(fila + 1);
        for (int col = 0; col < titulos.length; col++) {
            hoja.setValueAt(titulos[col], col, fila);
            pintarCelda(hoja, col, fila, COLOR_HEADER);
        }
    }

    private static void pintarCelda(Sheet hoja, int col, int fila, Color color) {
        MutableCell<?> celda = hoja.getCellAt(col, fila);
        if (celda != null) {
            celda.setBackgroundColor(color);
        }
    }

    private static double redondear1(float v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private static double redondear2(float v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static double redondear3(float v) {
        return Math.round(v * 1000.0) / 1000.0;
    }

    private static String jsonString(String s) {
        if (s == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format(Locale.US, "\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.append('"').toString();
    }

    private static String csvEscape(String s) {
        if (s == null) {
            return "";
        }
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    private static String indentar(String xml, int espacios) {
        StringBuilder pad = new StringBuilder();
        for (int i = 0; i < espacios; i++) {
            pad.append(' ');
        }
        String prefijo = pad.toString();
        return prefijo + xml.replace("\n", "\n" + prefijo) + "\n";
    }
}
