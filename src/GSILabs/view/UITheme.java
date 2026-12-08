package GSILabs.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/**
 * Paleta cromática, tipografía y fábrica de componentes visuales reutilizables para
 * la interfaz gráfica de escritorio {@link GSIIntelligenceApp} (Práctica 05).
 *
 * <p>Usa exclusivamente APIs estándar de {@code javax.swing} y {@code java.awt}
 * para garantizar autocontención total sin librerías externas.
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public final class UITheme {

    /** Azul marino corporativo para cabeceras y barras superiores. */
    public static final Color NAVY_DARK = new Color(22, 36, 71);

    /** Azul intermedio para encabezados de tablas y acentos secundarios. */
    public static final Color NAVY_MID = new Color(36, 59, 107);

    /** Azul primario de interacción para botones y barras destacadas. */
    public static final Color ACCENT_BLUE = new Color(37, 99, 235);

    /** Verde esmeralda para estados saludables, veracidad alta y confirmaciones. */
    public static final Color EMERALD = new Color(16, 185, 129);

    /** Ámbar para advertencias moderadas y métricas intermedias. */
    public static final Color AMBER = new Color(217, 119, 6);

    /** Rojo carmesí para alertas críticas y fraude detectado. */
    public static final Color CRIMSON = new Color(220, 38, 38);

    /** Fondo general gris perla suave del lienzo. */
    public static final Color BG_CANVAS = new Color(243, 245, 249);

    /** Fondo blanco puro de tarjetas y paneles de contenido. */
    public static final Color BG_CARD = Color.WHITE;

    /** Color sutil para bordes separadores. */
    public static final Color BORDER_SUBTLE = new Color(218, 226, 238);

    /** Texto principal de alto contraste. */
    public static final Color TEXT_PRIMARY = new Color(15, 23, 42);

    /** Texto secundario y subtítulos explicativos. */
    public static final Color TEXT_MUTED = new Color(71, 85, 105);

    /** Fondo de fila par en tablas con estilo cebra. */
    public static final Color TABLE_ALT_ROW = new Color(248, 250, 252);

    /** Fuente de título principal. */
    public static final Font FONT_TITLE = new Font("SansSerif", Font.BOLD, 18);

    /** Fuente de encabezado de sección. */
    public static final Font FONT_SECTION = new Font("SansSerif", Font.BOLD, 14);

    /** Fuente de valor numérico grande en tarjetas KPI. */
    public static final Font FONT_KPI_VALUE = new Font("SansSerif", Font.BOLD, 22);

    /** Fuente estándar de texto y celdas. */
    public static final Font FONT_BODY = new Font("SansSerif", Font.PLAIN, 12);

    /** Fuente en negrita para etiquetas y botones. */
    public static final Font FONT_BOLD = new Font("SansSerif", Font.BOLD, 12);

    /** Fuente pequeña para subtítulos y pies de tarjeta. */
    public static final Font FONT_SMALL = new Font("SansSerif", Font.PLAIN, 11);

    private UITheme() {
    }

    /**
     * Crea una tarjeta visual blanca con borde redondeado y título superior.
     *
     * @param title Título de la tarjeta (si es {@code null} o vacío, no se añade cabecera).
     * @return Panel {@link JPanel} con {@link BorderLayout} listo para añadir contenido en {@code CENTER}.
     */
    public static JPanel createCard(String title) {
        JPanel card = new JPanel(new BorderLayout(0, 8)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BG_CARD);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.setColor(BORDER_SUBTLE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(12, 14, 12, 14));
        if (title != null && !title.trim().isEmpty()) {
            JLabel lbl = new JLabel(title);
            lbl.setFont(FONT_SECTION);
            lbl.setForeground(NAVY_DARK);
            lbl.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_SUBTLE),
                    new EmptyBorder(0, 0, 6, 0)));
            card.add(lbl, BorderLayout.NORTH);
        }
        return card;
    }

    /**
     * Construye una tarjeta KPI compacta con barra de acento lateral coloreada.
     *
     * @param title       Nombre del indicador.
     * @param valueLabel  Etiqueta dinámica que mostrará el valor principal.
     * @param subLabel    Etiqueta dinámica con contexto adicional.
     * @param accentColor Color de acento de la tarjeta.
     * @return Panel estilizado de KPI.
     */
    public static JPanel createKpiCard(String title, JLabel valueLabel, JLabel subLabel, Color accentColor) {
        final Color acento = accentColor != null ? accentColor : ACCENT_BLUE;
        JPanel card = new JPanel(new BorderLayout(0, 4)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BG_CARD);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.setColor(acento);
                g2.fillRoundRect(0, 0, 6, getHeight() - 1, 6, 6);
                g2.setColor(BORDER_SUBTLE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(10, 14, 10, 12));
        card.setPreferredSize(new Dimension(170, 86));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(FONT_SMALL);
        lblTitle.setForeground(TEXT_MUTED);

        valueLabel.setFont(FONT_KPI_VALUE);
        valueLabel.setForeground(TEXT_PRIMARY);

        subLabel.setFont(FONT_SMALL);
        subLabel.setForeground(TEXT_MUTED);

        card.add(lblTitle, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        card.add(subLabel, BorderLayout.SOUTH);
        return card;
    }

    /**
     * Crea un botón con estilo corporativo plano de alto contraste.
     *
     * @param text Texto del botón.
     * @param bg   Color de fondo.
     * @return Botón configurado.
     */
    public static JButton createButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BOLD);
        btn.setBackground(bg != null ? bg : ACCENT_BLUE);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(7, 13, 7, 13));
        return btn;
    }

    /**
     * Crea un botón secundario claro con borde sutil.
     *
     * @param text Texto del botón.
     * @return Botón configurado.
     */
    public static JButton createSecondaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BOLD);
        btn.setBackground(new Color(236, 241, 249));
        btn.setForeground(NAVY_DARK);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1),
                new EmptyBorder(6, 12, 6, 12)));
        return btn;
    }

    /**
     * Aplica un estilo uniforme de alta legibilidad a una {@link JTable}.
     *
     * @param table Tabla a estilizar.
     */
    public static void styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setRowHeight(26);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(232, 237, 245));
        table.setSelectionBackground(new Color(219, 234, 254));
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_BOLD);
        header.setBackground(NAVY_MID);
        header.setForeground(Color.WHITE);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 30));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer zebra = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : TABLE_ALT_ROW);
                    c.setForeground(TEXT_PRIMARY);
                }
                setBorder(new EmptyBorder(0, 6, 0, 6));
                return c;
            }
        };
        table.setDefaultRenderer(Object.class, zebra);
        table.setDefaultRenderer(Integer.class, zebra);
        table.setDefaultRenderer(Float.class, zebra);
        table.setDefaultRenderer(Double.class, zebra);
    }

    /**
     * Envuelve un componente desplazable en un {@link JScrollPane} sin bordes duros.
     *
     * @param view Componente interno.
     * @return {@link JScrollPane} estilizado.
     */
    public static JScrollPane wrapScroll(Component view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(BorderFactory.createLineBorder(BORDER_SUBTLE, 1));
        sp.getViewport().setBackground(Color.WHITE);
        return sp;
    }
}
