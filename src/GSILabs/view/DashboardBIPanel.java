package GSILabs.view;

import GSILabs.intelligence.BIDashboardSnapshot;
import GSILabs.intelligence.CityOLAPSlice;
import GSILabs.intelligence.LocalKPISummary;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.util.Locale;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Pestaña 1 de la suite gráfica: <b>Cuadro de Mando Ejecutivo BI (EIS / OLAP)</b>.
 *
 * <p>Presenta información concentrada, filtrada, ordenada y navegable (Tema 1.b y Tema 4.b):
 * 6 tarjetas KPI superiores, gráficos vectoriales {@code Java2D} de reputación Bayesiana
 * y demografía, tabla OLAP por ciudades, tabla analítica de locales y panel de consejos
 * directivos proactivos.
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class DashboardBIPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient JLabel valLocales = new JLabel("0");
    private final transient JLabel subLocales = new JLabel("0 usuarios");
    private final transient JLabel valMedia = new JLabel("0.00 ★");
    private final transient JLabel subMedia = new JLabel("Bruta: 0.00 ★");
    private final transient JLabel valRespuesta = new JLabel("0.0%");
    private final transient JLabel subRespuesta = new JLabel("0 contestaciones");
    private final transient JLabel valVeracidad = new JLabel("100.0%");
    private final transient JLabel subVeracidad = new JLabel("Calidad del dato");
    private final transient JLabel valAlertas = new JLabel("0");
    private final transient JLabel subAlertas = new JLabel("0 críticas");
    private final transient JLabel valRmse = new JLabel("0.00");
    private final transient JLabel subRmse = new JLabel("Precisión SR (LOO)");

    private final transient AnalyticsChartsPanel.RankingBarChartPanel rankingChart = new AnalyticsChartsPanel.RankingBarChartPanel();
    private final transient AnalyticsChartsPanel.DistributionCohortChartPanel distChart = new AnalyticsChartsPanel.DistributionCohortChartPanel();

    private final transient DefaultTableModel modeloCiudades;
    private final transient DefaultTableModel modeloLocales;
    private final transient JTextArea txtInsights = new JTextArea();

    /**
     * Construye el panel completo del cuadro de mando ejecutivo BI.
     */
    public DashboardBIPanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(UITheme.BG_CANVAS);
        setBorder(new EmptyBorder(12, 14, 12, 14));

        // Fila superior: 6 tarjetas KPI
        JPanel kpiRow = new JPanel(new GridLayout(1, 6, 10, 0));
        kpiRow.setOpaque(false);
        kpiRow.add(UITheme.createKpiCard("Locales Activos", valLocales, subLocales, UITheme.ACCENT_BLUE));
        kpiRow.add(UITheme.createKpiCard("Media Limpia Global", valMedia, subMedia, UITheme.EMERALD));
        kpiRow.add(UITheme.createKpiCard("Respuesta Dueños", valRespuesta, subRespuesta, UITheme.NAVY_MID));
        kpiRow.add(UITheme.createKpiCard("Veracidad Datos", valVeracidad, subVeracidad, UITheme.EMERALD));
        kpiRow.add(UITheme.createKpiCard("Alertas Fraude", valAlertas, subAlertas, UITheme.CRIMSON));
        kpiRow.add(UITheme.createKpiCard("RMSE Recomendador", valRmse, subRmse, UITheme.AMBER));
        add(kpiRow, BorderLayout.NORTH);

        // Columna izquierda: 2 gráficos Java2D
        JPanel leftCharts = new JPanel(new GridLayout(2, 1, 0, 10));
        leftCharts.setOpaque(false);

        JPanel cardRankChart = UITheme.createCard("Comparativa Reputación: Media Bayesiana Limpia vs. Bruta");
        cardRankChart.add(rankingChart, BorderLayout.CENTER);

        JPanel cardDistChart = UITheme.createCard("Distribución de Estrellas y Segmentación por Edad (OLAP)");
        cardDistChart.add(distChart, BorderLayout.CENTER);

        leftCharts.add(cardRankChart);
        leftCharts.add(cardDistChart);

        // Columna derecha: Cubo OLAP Ciudades + Ranking Locales + Insights
        JPanel rightTables = new JPanel(new GridLayout(3, 1, 0, 10));
        rightTables.setOpaque(false);

        modeloCiudades = new DefaultTableModel(
                new String[]{"Ciudad", "Locales", "B/R/P", "Reviews", "Media", "Reservas", "Líder"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tblCiudades = new JTable(modeloCiudades);
        UITheme.styleTable(tblCiudades);
        int[] anchosCiudades = {80, 50, 55, 55, 50, 55, 130};
        for (int i = 0; i < anchosCiudades.length; i++) {
            tblCiudades.getColumnModel().getColumn(i).setPreferredWidth(anchosCiudades[i]);
        }
        JPanel cardCiudades = UITheme.createCard("Cubo OLAP Geográfico por Ciudad");
        cardCiudades.add(UITheme.wrapScroll(tblCiudades), BorderLayout.CENTER);

        modeloLocales = new DefaultTableModel(
                new String[]{"Local", "Tipo", "Ciudad", "Rev.", "Bruta", "Bayesiana", "Resp.%", "Alertas"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tblLocales = new JTable(modeloLocales);
        UITheme.styleTable(tblLocales);
        int[] anchosLocales = {140, 75, 75, 40, 48, 65, 52, 50};
        for (int i = 0; i < anchosLocales.length; i++) {
            tblLocales.getColumnModel().getColumn(i).setPreferredWidth(anchosLocales[i]);
        }
        JPanel cardLocales = UITheme.createCard("Ranking Analítico de Locales (Orden Bayesiano)");
        cardLocales.add(UITheme.wrapScroll(tblLocales), BorderLayout.CENTER);

        txtInsights.setEditable(false);
        txtInsights.setLineWrap(true);
        txtInsights.setWrapStyleWord(true);
        txtInsights.setFont(UITheme.FONT_SMALL);
        txtInsights.setForeground(UITheme.TEXT_PRIMARY);
        txtInsights.setBackground(new Color(248, 250, 252));
        txtInsights.setBorder(new EmptyBorder(6, 8, 6, 8));
        JPanel cardInsights = UITheme.createCard("Consejos Directivos Proactivos (DSS / BI)");
        cardInsights.add(UITheme.wrapScroll(txtInsights), BorderLayout.CENTER);

        rightTables.add(cardCiudades);
        rightTables.add(cardLocales);
        rightTables.add(cardInsights);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftCharts, rightTables);
        split.setResizeWeight(0.49);
        split.setBorder(null);
        split.setOpaque(false);
        add(split, BorderLayout.CENTER);
    }

    /**
     * Actualiza todos los indicadores, gráficos y tablas con la instantánea BI recibida.
     *
     * @param snap Instantánea {@link BIDashboardSnapshot} actualizada.
     */
    public void actualizar(BIDashboardSnapshot snap) {
        if (snap == null) {
            return;
        }
        valLocales.setText(String.valueOf(snap.getTotalLocales()));
        subLocales.setText(snap.getTotalClientes() + " clientes · " + snap.getTotalDuenos() + " dueños");

        valMedia.setText(String.format(Locale.US, "%.2f ★", snap.getValoracionMediaLimpia()));
        subMedia.setText(String.format(Locale.US, "Bruta: %.2f ★ (%d rev.)",
                snap.getValoracionMediaBruta(), snap.getTotalReviews()));

        valRespuesta.setText(String.format(Locale.US, "%.1f%%", snap.getTasaRespuestaGlobal()));
        subRespuesta.setText(snap.getTotalContestaciones() + " contestadas · " + snap.getTotalReservas() + " res.");

        valVeracidad.setText(String.format(Locale.US, "%.1f%%", snap.getIndiceVeracidadDatos()));
        subVeracidad.setText(snap.getIndiceVeracidadDatos() >= 85f ? "Calidad óptima" : "Requiere revisión SE");

        valAlertas.setText(String.valueOf(snap.getAlertasActivas()));
        valAlertas.setForeground(snap.getAlertasActivas() > 0 ? UITheme.CRIMSON : UITheme.EMERALD);
        subAlertas.setText(snap.getAlertasCriticas() + " crítica(s) activa(s)");

        valRmse.setText(String.format(Locale.US, "%.2f", snap.getRmseRecomendador()));
        subRmse.setText("Error LOO escala 0–5");

        rankingChart.setDatos(snap.getRankingLocales());
        distChart.setSnapshot(snap);

        modeloCiudades.setRowCount(0);
        for (CityOLAPSlice c : snap.getCuboCiudades()) {
            modeloCiudades.addRow(new Object[]{
                c.getCiudad(),
                c.getTotalLocales(),
                c.getNumBares() + "/" + c.getNumRestaurantes() + "/" + c.getNumPubs(),
                c.getTotalReviews(),
                String.format(Locale.US, "%.2f", c.getValoracionMedia()),
                c.getTotalReservas(),
                c.getMejorLocalNombre()
            });
        }

        modeloLocales.setRowCount(0);
        for (LocalKPISummary k : snap.getRankingLocales()) {
            modeloLocales.addRow(new Object[]{
                k.getLocal().getNombre(),
                k.getTipoLocal(),
                k.getCiudad(),
                k.getNumReviews(),
                String.format(Locale.US, "%.2f", k.getMediaBruta()),
                String.format(Locale.US, "%.2f", k.getMediaBayesiana()),
                String.format(Locale.US, "%.0f%%", k.getTasaRespuestaDueno()),
                k.getAlertasFraude()
            });
        }

        StringBuilder sbInsights = new StringBuilder();
        for (String ins : snap.getInsightsDirectivos()) {
            if (sbInsights.length() > 0) {
                sbInsights.append("\n");
            }
            sbInsights.append("• ").append(ins);
        }
        txtInsights.setText(sbInsights.toString());
        txtInsights.setCaretPosition(0);
    }
}
