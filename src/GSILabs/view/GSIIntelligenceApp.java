package GSILabs.view;

import GSILabs.controller.GSIController;
import GSILabs.intelligence.BIDashboardSnapshot;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;

/**
 * Aplicación gráfica principal de escritorio de la Práctica 05:
 * <b>GSIGR02 — Panel de Análisis BI, Recomendación y Auditoría</b>
 * (Grupo 02 — Gestión de Sistemas de Información, UPNA).
 *
 * <p>Integra en cinco pestañas organizativas los módulos desarrollados en toda la asignatura:
 * Cuadro de Mando BI/OLAP (EIS/DSS), Portal Cliente y Recomendador Híbrido (CRM/SR),
 * Portal Propietario y Benchmarking (MIS), Auditoría con Sistema Experto Antifraude (SE)
 * y Catálogo con Interoperabilidad ODS/XML/JSON/CSV y conexión Java RMI en vivo.
 *
 * <p>Soporta además el argumento {@code --smoke-test} para verificar la construcción
 * y el renderizado offscreen de todas las vistas sin abrir ventana interactiva.
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class GSIIntelligenceApp extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient GSIController controller;
    private final transient JLabel badgeConexion = new JLabel("● MODO LOCAL AUTÓNOMO");
    private final transient JTabbedPane tabs = new JTabbedPane();

    private final transient DashboardBIPanel dashboardPanel;
    private final transient RecommenderClientPanel clientPanel;
    private final transient OwnerMISPanel ownerPanel;
    private final transient ExpertAuditPanel auditPanel;
    private final transient SystemExplorerPanel explorerPanel;

    /**
     * Construye el contenedor principal de la suite gráfica sobre un controlador dado.
     *
     * @param controller Controlador MVC dual (Local/RMI). Si es {@code null}, crea uno por defecto.
     */
    public GSIIntelligenceApp(GSIController controller) {
        this.controller = controller != null ? controller : new GSIController();

        setLayout(new BorderLayout());
        setBackground(UITheme.BG_CANVAS);

        // Barra superior corporativa
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(UITheme.NAVY_DARK);
        header.setBorder(new EmptyBorder(10, 16, 10, 16));

        JPanel titleBox = new JPanel(new BorderLayout(0, 2));
        titleBox.setOpaque(false);
        JLabel lblTitle = new JLabel("GSIGR02 · Panel de Análisis BI, Recomendación y Auditoría");
        lblTitle.setFont(UITheme.FONT_TITLE);
        lblTitle.setForeground(Color.WHITE);
        JLabel lblSub = new JLabel("Grupo 02 · Gestión de Sistemas de Información (UPNA 2026/2027)");
        lblSub.setFont(UITheme.FONT_SMALL);
        lblSub.setForeground(new Color(191, 219, 254));
        titleBox.add(lblTitle, BorderLayout.NORTH);
        titleBox.add(lblSub, BorderLayout.SOUTH);

        JPanel actionsBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        actionsBox.setOpaque(false);

        badgeConexion.setFont(UITheme.FONT_BOLD);
        badgeConexion.setForeground(Color.WHITE);
        badgeConexion.setOpaque(true);
        badgeConexion.setBackground(UITheme.ACCENT_BLUE);
        badgeConexion.setBorder(new EmptyBorder(5, 10, 5, 10));
        actionsBox.add(badgeConexion);

        JButton btnRefrescar = UITheme.createButton("Actualizar", UITheme.NAVY_MID);
        btnRefrescar.addActionListener(e -> refrescarTodo());
        actionsBox.add(btnRefrescar);

        JButton btnExpOds = UITheme.createButton("Exportar ODS", UITheme.EMERALD);
        actionsBox.add(btnExpOds);

        JButton btnExpJson = UITheme.createButton("Exportar JSON", UITheme.ACCENT_BLUE);
        actionsBox.add(btnExpJson);

        header.add(titleBox, BorderLayout.WEST);
        header.add(actionsBox, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // Pestañas organizativas
        Runnable callbackRefresco = this::refrescarTodo;
        dashboardPanel = new DashboardBIPanel();
        clientPanel = new RecommenderClientPanel(this.controller, callbackRefresco);
        ownerPanel = new OwnerMISPanel(this.controller, callbackRefresco);
        auditPanel = new ExpertAuditPanel(this.controller, callbackRefresco);
        explorerPanel = new SystemExplorerPanel(this.controller, callbackRefresco);

        btnExpOds.addActionListener(e -> explorerPanel.exportarBI("ODS", "informe_BI_Gr02.ods"));
        btnExpJson.addActionListener(e -> explorerPanel.exportarBI("JSON", "informe_BI_Gr02.json"));

        tabs.setFont(UITheme.FONT_BOLD);
        tabs.setBackground(Color.WHITE);
        tabs.setForeground(UITheme.TEXT_PRIMARY);
        tabs.setBorder(BorderFactory.createEmptyBorder(4, 6, 6, 6));
        tabs.addTab("1. Cuadro de Mando BI (EIS/OLAP)", dashboardPanel);
        tabs.addTab("2. Portal Cliente & Recomendador (SR)", clientPanel);
        tabs.addTab("3. Portal Propietario (MIS)", ownerPanel);
        tabs.addTab("4. Auditoría Sistema Experto (SE)", auditPanel);
        tabs.addTab("5. Catálogo, Interoperabilidad & RMI", explorerPanel);

        add(tabs, BorderLayout.CENTER);
        refrescarTodo();
    }

    /**
     * Devuelve el componente de pestañas principal.
     *
     * @return {@link JTabbedPane} de la aplicación.
     */
    public JTabbedPane getTabs() {
        return tabs;
    }

    /**
     * Recarga los datos desde el controlador (local o RMI) y actualiza sincronizadamente
     * las cinco pestañas y el indicador de estado de conexión.
     */
    public void refrescarTodo() {
        badgeConexion.setText("● " + controller.getEstadoConexionTexto());
        badgeConexion.setBackground(controller.isModoRemoto() ? UITheme.EMERALD : UITheme.ACCENT_BLUE);
        try {
            BIDashboardSnapshot snap = controller.obtenerSnapshotBI();
            dashboardPanel.actualizar(snap);
            clientPanel.refrescar();
            ownerPanel.refrescar(snap);
            auditPanel.refrescar(snap);
            explorerPanel.refrescar();
        } catch (Exception ex) {
            badgeConexion.setText("● ERROR DE CONEXIÓN RMI");
            badgeConexion.setBackground(UITheme.CRIMSON);
            if (!GraphicsEnvironment.isHeadless() && isShowing()) {
                JOptionPane.showMessageDialog(this,
                        "No se pudo comunicar con el servidor RMI (" + ex.getMessage()
                                + "). Puedes reconectar o volver a Modo Local en la pestaña 5.",
                        "Pérdida de conexión RMI", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    /**
     * Renderiza la aplicación completa con la pestaña indicada sobre una imagen en memoria
     * ({@link BufferedImage}) sin necesidad de mostrar una ventana en pantalla.
     * Útil para pruebas automatizadas de vista y generación de documentación.
     *
     * @param tabIndex Índice de la pestaña ({@code 0..4}).
     * @param width    Ancho de la captura en píxeles.
     * @param height   Alto de la captura en píxeles.
     * @return Imagen renderizada con la interfaz completa.
     */
    public BufferedImage renderOffscreen(int tabIndex, int width, int height) {
        if (tabIndex >= 0 && tabIndex < tabs.getTabCount()) {
            tabs.setSelectedIndex(tabIndex);
        }
        if (!GraphicsEnvironment.isHeadless() && getParent() == null) {
            JFrame offFrame = new JFrame();
            offFrame.setContentPane(this);
            offFrame.setSize(width, height);
            offFrame.addNotify();
            setSize(width, height);
            layoutRecursivo(this);
            BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = img.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            paint(g2);
            g2.dispose();
            offFrame.setContentPane(new JPanel());
            offFrame.dispose();
            return img;
        }
        setSize(width, height);
        layoutRecursivo(this);
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        paint(g2);
        g2.dispose();
        return img;
    }

    private static void layoutRecursivo(Component comp) {
        comp.doLayout();
        if (comp instanceof Container) {
            for (Component child : ((Container) comp).getComponents()) {
                layoutRecursivo(child);
            }
        }
    }

    /**
     * Punto de entrada principal de la aplicación gráfica GSIGR02 (Práctica 05).
     *
     * <p>Admite opcionalmente:
     * <ul>
     *   <li>{@code --smoke-test}: valida la inicialización y renderizado offscreen de las 5 pestañas y finaliza.</li>
     *   <li>{@code --export-screens <carpeta>}: guarda capturas PNG offscreen de las 5 pestañas en la carpeta relativa indicada y finaliza.</li>
     * </ul>
     *
     * @param args Argumentos opcionales de línea de comandos.
     */
    public static void main(String[] args) {
        if (args != null && args.length >= 1 && "--smoke-test".equalsIgnoreCase(args[0])) {
            GSIIntelligenceApp app = new GSIIntelligenceApp(new GSIController());
            for (int i = 0; i < app.getTabs().getTabCount(); i++) {
                BufferedImage img = app.renderOffscreen(i, 1280, 800);
                if (img.getWidth() != 1280 || img.getHeight() != 800) {
                    System.err.println("Error de renderizado offscreen en pestaña " + i);
                    System.exit(1);
                }
            }
            System.out.println("Smoke-test gráfico completado correctamente (5/5 pestañas renderizadas).");
            return;
        }

        if (args != null && args.length >= 2 && "--export-screens".equalsIgnoreCase(args[0])) {
            try {
                File dir = new File(args[1]);
                if (!dir.exists()) {
                    dir.mkdirs();
                }
                GSIIntelligenceApp app = new GSIIntelligenceApp(new GSIController());
                String[] nombres = {"tab1_bi.png", "tab2_recommender.png", "tab3_owner.png", "tab4_audit.png", "tab5_explorer.png"};
                for (int i = 0; i < nombres.length; i++) {
                    BufferedImage img = app.renderOffscreen(i, 1280, 780);
                    ImageIO.write(img, "png", new File(dir, nombres[i]));
                }
                System.out.println("Capturas offscreen generadas en " + dir.getPath());
            } catch (Exception e) {
                System.err.println("Error exportando capturas: " + e.getMessage());
                System.exit(1);
            }
            return;
        }

        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("Entorno sin interfaz gráfica (headless). Ejecuta con --smoke-test o en un escritorio gráfico.");
            return;
        }

        try {
            // Se usa el LookAndFeel multiplataforma (Metal) para evitar que temas oscuros del sistema
            // (p. ej. GTK en Linux) apliquen texto blanco sobre tarjetas o fondos claros personalizados.
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("GSIGR02 — Gestión de Sistemas de Información (Práctica 05)");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setMinimumSize(new Dimension(1080, 700));
            frame.setPreferredSize(new Dimension(1280, 820));
            frame.setContentPane(new GSIIntelligenceApp(new GSIController()));
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
