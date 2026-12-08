package GSILabs.view;

import GSILabs.intelligence.BIDashboardSnapshot;
import GSILabs.intelligence.CohortAnalyticsSlice;
import GSILabs.intelligence.LocalKPISummary;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import javax.swing.JPanel;

/**
 * Componentes vectoriales de visualización analítica construidos con {@code Java2D}
 * (Tema 2.b: Generadores de vistas e información gráfica interactiva) sin librerías externas.
 *
 * <p>Proporciona tres visualizaciones ejecutivas especializadas:
 * <ul>
 *   <li>{@link RankingBarChartPanel}: comparativa horizontal Media Bruta vs. Media Bayesiana Limpia.</li>
 *   <li>{@link DistributionCohortChartPanel}: histograma de estrellas ({@code 0..5}) y cohortes de edad.</li>
 *   <li>{@link VeracityGaugePanel}: velocímetro semicircular de calidad y veracidad del dato ({@code 0..100%}).</li>
 * </ul>
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public final class AnalyticsChartsPanel {

    private AnalyticsChartsPanel() {
    }

    /**
     * Gráfico de barras horizontales comparando la valoración media bruta frente
     * a la valoración Bayesiana limpia (sin fraude) de los principales locales.
     */
    public static class RankingBarChartPanel extends JPanel {

        private static final long serialVersionUID = 1L;
        private transient List<LocalKPISummary> datos = Collections.emptyList();

        /**
         * Constructor por defecto del gráfico de ranking comparativo.
         */
        public RankingBarChartPanel() {
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(520, 250));
        }

        /**
         * Actualiza los datos representados en el gráfico y solicita repintado.
         *
         * @param ranking Lista de resúmenes KPI ordenados.
         */
        public void setDatos(List<LocalKPISummary> ranking) {
            this.datos = ranking != null ? ranking : Collections.emptyList();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            // Leyenda superior
            g2.setFont(UITheme.FONT_SMALL);
            g2.setColor(UITheme.ACCENT_BLUE);
            g2.fillRoundRect(10, 6, 12, 10, 3, 3);
            g2.setColor(UITheme.TEXT_PRIMARY);
            g2.drawString("Media Bayesiana Limpia", 26, 15);

            g2.setColor(new Color(148, 163, 184));
            g2.fillRoundRect(185, 6, 12, 10, 3, 3);
            g2.setColor(UITheme.TEXT_PRIMARY);
            g2.drawString("Media Bruta", 201, 15);

            g2.setColor(UITheme.CRIMSON);
            g2.fillOval(295, 7, 9, 9);
            g2.setColor(UITheme.TEXT_PRIMARY);
            g2.drawString("Con alerta fraude", 308, 15);

            if (datos.isEmpty()) {
                g2.setColor(UITheme.TEXT_MUTED);
                g2.setFont(UITheme.FONT_BODY);
                g2.drawString("No hay locales registrados para graficar.", 20, h / 2);
                g2.dispose();
                return;
            }

            int maxItems = Math.min(7, datos.size());
            int topMargin = 28;
            int bottomMargin = 16;
            int leftMargin = 158;
            int rightMargin = 58;
            int chartW = Math.max(80, w - leftMargin - rightMargin);
            int availH = Math.max(80, h - topMargin - bottomMargin);
            int rowH = availH / maxItems;

            // Líneas guía verticales (0..5 estrellas)
            g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
            for (int tick = 0; tick <= 5; tick++) {
                int x = leftMargin + (int) ((tick / 5.0) * chartW);
                g2.setColor(new Color(235, 240, 248));
                g2.drawLine(x, topMargin - 2, x, h - bottomMargin);
                g2.setColor(UITheme.TEXT_MUTED);
                g2.drawString(tick + "★", x - 6, h - 3);
            }

            FontMetrics fmLabel = g2.getFontMetrics(UITheme.FONT_SMALL);
            for (int i = 0; i < maxItems; i++) {
                LocalKPISummary k = datos.get(i);
                int yBase = topMargin + i * rowH;
                int barH = Math.max(7, Math.min(11, (rowH - 8) / 2));

                String nombre = truncar(k.getLocal().getNombre(), 22);
                g2.setFont(UITheme.FONT_SMALL);
                g2.setColor(UITheme.TEXT_PRIMARY);
                int textY = yBase + rowH / 2 + fmLabel.getAscent() / 3;
                g2.drawString(nombre, 8, textY);

                if (k.getAlertasFraude() > 0) {
                    g2.setColor(UITheme.CRIMSON);
                    g2.fillOval(leftMargin - 14, yBase + (rowH / 2) - 4, 8, 8);
                }

                // Barra 1: Media Bayesiana Limpia
                int wBayes = (int) Math.round((Math.min(5f, Math.max(0f, k.getMediaBayesiana())) / 5.0) * chartW);
                g2.setColor(k.getMediaBayesiana() >= 4.0f ? UITheme.EMERALD : UITheme.ACCENT_BLUE);
                g2.fillRoundRect(leftMargin, yBase + 3, Math.max(2, wBayes), barH, 5, 5);

                // Barra 2: Media Bruta
                int wBruta = (int) Math.round((Math.min(5f, Math.max(0f, k.getMediaBruta())) / 5.0) * chartW);
                g2.setColor(new Color(148, 163, 184));
                g2.fillRoundRect(leftMargin, yBase + 4 + barH, Math.max(2, wBruta), Math.max(5, barH - 2), 4, 4);

                // Etiqueta de valores
                g2.setFont(new Font("SansSerif", Font.BOLD, 10));
                g2.setColor(UITheme.NAVY_DARK);
                String valTxt = String.format(Locale.US, "%.2f", k.getMediaBayesiana());
                g2.drawString(valTxt, leftMargin + Math.max(wBayes, wBruta) + 6, yBase + 3 + barH);
            }

            g2.dispose();
        }
    }

    /**
     * Panel combinado con histograma de distribución de estrellas ({@code 0..5★})
     * y comparativa de valoraciones por cohorte demográfica de edad.
     */
    public static class DistributionCohortChartPanel extends JPanel {

        private static final long serialVersionUID = 1L;
        private transient int[] estrellas = new int[6];
        private transient List<CohortAnalyticsSlice> cohortes = Collections.emptyList();

        /**
         * Constructor por defecto del gráfico combinado de estrellas y cohortes.
         */
        public DistributionCohortChartPanel() {
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(520, 230));
        }

        /**
         * Actualiza los datos desde una instantánea de Business Intelligence.
         *
         * @param snapshot Instantánea BI actual.
         */
        public void setSnapshot(BIDashboardSnapshot snapshot) {
            if (snapshot != null) {
                this.estrellas = snapshot.getDistribucionEstrellas();
                this.cohortes = snapshot.getCuboCohortes();
            } else {
                this.estrellas = new int[6];
                this.cohortes = Collections.emptyList();
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int midX = w / 2;

            // Separador vertical central
            g2.setColor(UITheme.BORDER_SUBTLE);
            g2.drawLine(midX, 8, midX, h - 8);

            // Mitad izquierda: Distribución de estrellas (5 -> 0)
            g2.setFont(UITheme.FONT_BOLD);
            g2.setColor(UITheme.NAVY_DARK);
            g2.drawString("Distribución de Estrellas", 10, 18);

            int totalRevs = 0;
            int maxStar = 1;
            for (int c : estrellas) {
                totalRevs += c;
                if (c > maxStar) {
                    maxStar = c;
                }
            }

            int barAreaW = Math.max(60, midX - 96);
            int rowH = Math.max(22, (h - 34) / 6);
            Color[] starColors = {
                UITheme.CRIMSON, new Color(239, 68, 68), UITheme.AMBER,
                new Color(234, 179, 8), UITheme.ACCENT_BLUE, UITheme.EMERALD
            };

            g2.setFont(UITheme.FONT_SMALL);
            for (int s = 5; s >= 0; s--) {
                int idx = 5 - s;
                int y = 28 + idx * rowH;
                g2.setColor(UITheme.TEXT_PRIMARY);
                g2.drawString(s + " ★", 12, y + 13);

                int count = estrellas[s];
                int bw = (int) Math.round(((double) count / maxStar) * barAreaW);
                g2.setColor(new Color(241, 245, 249));
                g2.fillRoundRect(42, y + 3, barAreaW, 13, 5, 5);
                if (count > 0) {
                    g2.setColor(starColors[s]);
                    g2.fillRoundRect(42, y + 3, Math.max(4, bw), 13, 5, 5);
                }

                int pct = totalRevs > 0 ? Math.round(100f * count / totalRevs) : 0;
                g2.setColor(UITheme.TEXT_MUTED);
                g2.drawString(count + " (" + pct + "%)", 46 + barAreaW, y + 13);
            }

            // Mitad derecha: Cohortes de edad OLAP
            int rightStart = midX + 14;
            g2.setFont(UITheme.FONT_BOLD);
            g2.setColor(UITheme.NAVY_DARK);
            g2.drawString("Cohortes de Edad (Media Limpia)", rightStart, 18);

            int cohortCount = Math.max(1, cohortes.size());
            int cRowH = Math.max(30, (h - 36) / cohortCount);
            int cBarW = Math.max(55, w - rightStart - 72);

            for (int i = 0; i < cohortes.size(); i++) {
                CohortAnalyticsSlice c = cohortes.get(i);
                int y = 30 + i * cRowH;
                g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
                g2.setColor(UITheme.TEXT_PRIMARY);
                String label = c.getEtiquetaCohorte() + " [" + c.getNumReviews() + " rev · " + c.getCategoriaPreferida() + "]";
                g2.drawString(truncar(label, 48), rightStart, y + 10);

                int bw = (int) Math.round((Math.min(5f, Math.max(0f, c.getValoracionMedia())) / 5.0) * cBarW);
                g2.setColor(new Color(241, 245, 249));
                g2.fillRoundRect(rightStart, y + 15, cBarW, 11, 5, 5);
                if (c.getValoracionMedia() > 0f) {
                    g2.setColor(UITheme.NAVY_MID);
                    g2.fillRoundRect(rightStart, y + 15, Math.max(4, bw), 11, 5, 5);
                }
                g2.setFont(new Font("SansSerif", Font.BOLD, 10));
                g2.setColor(UITheme.NAVY_DARK);
                g2.drawString(String.format(Locale.US, "%.2f★", c.getValoracionMedia()),
                        rightStart + cBarW + 6, y + 24);
            }

            g2.dispose();
        }
    }

    /**
     * Velocímetro semicircular (Gauge) para representar visualmente el Índice de Veracidad
     * de Datos ({@code 0..100%}) en la pestaña del Sistema Experto Antifraude.
     */
    public static class VeracityGaugePanel extends JPanel {

        private static final long serialVersionUID = 1L;
        private transient float porcentaje = 100f;

        /**
         * Constructor por defecto del velocímetro de veracidad.
         */
        public VeracityGaugePanel() {
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(220, 120));
        }

        /**
         * Establece el porcentaje de veracidad a mostrar ({@code 0..100}).
         *
         * @param porcentaje Porcentaje de calidad/veracidad del dato.
         */
        public void setPorcentaje(float porcentaje) {
            this.porcentaje = Math.max(0f, Math.min(100f, porcentaje));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int diam = Math.min(w - 36, (h - 24) * 2);
            int x = (w - diam) / 2;
            int y = 14;

            g2.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(226, 232, 240));
            g2.draw(new Arc2D.Double(x, y, diam, diam, 180, -180, Arc2D.OPEN));

            Color arcColor = porcentaje >= 85f ? UITheme.EMERALD
                    : (porcentaje >= 65f ? UITheme.AMBER : UITheme.CRIMSON);
            g2.setColor(arcColor);
            double extent = -(porcentaje / 100.0) * 180.0;
            g2.draw(new Arc2D.Double(x, y, diam, diam, 180, extent, Arc2D.OPEN));

            String pctText = String.format(Locale.US, "%.1f%%", porcentaje);
            g2.setFont(new Font("SansSerif", Font.BOLD, 22));
            g2.setColor(UITheme.TEXT_PRIMARY);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(pctText, (w - fm.stringWidth(pctText)) / 2, y + (diam / 2) - 4);

            String sub = "Veracidad del Dato";
            g2.setFont(UITheme.FONT_SMALL);
            g2.setColor(UITheme.TEXT_MUTED);
            FontMetrics fmSub = g2.getFontMetrics();
            g2.drawString(sub, (w - fmSub.stringWidth(sub)) / 2, y + (diam / 2) + 14);

            g2.dispose();
        }
    }

    private static String truncar(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
