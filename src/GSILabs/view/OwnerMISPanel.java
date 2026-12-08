package GSILabs.view;

import GSILabs.BModel.Contestacion;
import GSILabs.BModel.Dueño;
import GSILabs.BModel.Local;
import GSILabs.BModel.Review;
import GSILabs.controller.GSIController;
import GSILabs.intelligence.BIDashboardSnapshot;
import GSILabs.intelligence.CityOLAPSlice;
import GSILabs.intelligence.LocalKPISummary;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Pestaña 3 de la suite gráfica: <b>Portal Propietario y Benchmarking Competitivo (MIS / DSS)</b>.
 *
 * <p>Proporciona a cada {@link Dueño} una vista de gestión (MIS) sobre su cartera de locales,
 * comparando su reputación limpia frente a la media competitiva de su ciudad, mostrando
 * sus reservas activas y permitiendo contestar directamente las reviews pendientes.
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class OwnerMISPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient GSIController controller;
    private final transient Runnable onDataChanged;

    private final transient JComboBox<String> cmbDuenos = new JComboBox<>();
    private final transient JLabel valLocales = new JLabel("0");
    private final transient JLabel subLocales = new JLabel("En propiedad");
    private final transient JLabel valMedia = new JLabel("0.00 ★");
    private final transient JLabel subMedia = new JLabel("Reputación limpia");
    private final transient JLabel valReviews = new JLabel("0");
    private final transient JLabel subReviews = new JLabel("Total opiniones");
    private final transient JLabel valPendientes = new JLabel("0");
    private final transient JLabel subPendientes = new JLabel("Sin contestación");

    private final transient DefaultTableModel modeloLocales;
    private final transient DefaultTableModel modeloReviews;
    private final transient JTable tablaReviews;
    private final transient JTextField txtContestacion = new JTextField(28);

    private final transient List<Review> reviewsMostradas = new ArrayList<>();
    private transient BIDashboardSnapshot ultimoSnapshot;
    private transient boolean actualizando = false;

    /**
     * Construye el portal de gestión para propietarios.
     *
     * @param controller    Controlador MVC dual.
     * @param onDataChanged Callback invocado al registrar una contestación.
     */
    public OwnerMISPanel(GSIController controller, Runnable onDataChanged) {
        this.controller = controller;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(12, 12));
        setBackground(UITheme.BG_CANVAS);
        setBorder(new EmptyBorder(12, 14, 12, 14));

        // Cabecera: selector de dueño + 4 KPIs de cartera
        JPanel topWrapper = new JPanel(new BorderLayout(0, 10));
        topWrapper.setOpaque(false);

        JPanel selectorBar = UITheme.createCard(null);
        selectorBar.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 4));
        selectorBar.add(new JLabel("Propietario activo:"));
        cmbDuenos.setFont(UITheme.FONT_BOLD);
        cmbDuenos.addActionListener(e -> {
            if (!actualizando) {
                recargarCartera();
            }
        });
        selectorBar.add(cmbDuenos);
        topWrapper.add(selectorBar, BorderLayout.NORTH);

        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 10, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.add(UITheme.createKpiCard("Locales en Cartera", valLocales, subLocales, UITheme.ACCENT_BLUE));
        kpiGrid.add(UITheme.createKpiCard("Media Cartera", valMedia, subMedia, UITheme.EMERALD));
        kpiGrid.add(UITheme.createKpiCard("Reviews Recibidas", valReviews, subReviews, UITheme.NAVY_MID));
        kpiGrid.add(UITheme.createKpiCard("Pendientes de Respuesta", valPendientes, subPendientes, UITheme.AMBER));
        topWrapper.add(kpiGrid, BorderLayout.CENTER);

        add(topWrapper, BorderLayout.NORTH);

        // Izquierda: tabla benchmarking de locales
        modeloLocales = new DefaultTableModel(
                new String[]{"Local", "Ciudad", "Media Limpia", "Media Ciudad", "Diferencial", "Reservas", "Alertas"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tblLocales = new JTable(modeloLocales);
        UITheme.styleTable(tblLocales);
        int[] anchosLocales = {140, 80, 85, 85, 75, 65, 55};
        for (int i = 0; i < anchosLocales.length; i++) {
            tblLocales.getColumnModel().getColumn(i).setPreferredWidth(anchosLocales[i]);
        }
        JPanel leftCard = UITheme.createCard("Benchmarking Competitivo de la Cartera frente a su Ciudad");
        leftCard.add(UITheme.wrapScroll(tblLocales), BorderLayout.CENTER);

        // Derecha: tabla reviews + formulario contestación
        modeloReviews = new DefaultTableModel(
                new String[]{"Local", "Cliente", "Nota", "Fecha", "Comentario", "Contestación Oficial"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tablaReviews = new JTable(modeloReviews);
        UITheme.styleTable(tablaReviews);
        int[] anchosReviews = {120, 80, 45, 85, 180, 170};
        for (int i = 0; i < anchosReviews.length; i++) {
            tablaReviews.getColumnModel().getColumn(i).setPreferredWidth(anchosReviews[i]);
        }

        JPanel rightCard = UITheme.createCard("Gestión de Opiniones y Contestaciones Oficiales");
        rightCard.add(UITheme.wrapScroll(tablaReviews), BorderLayout.CENTER);

        JPanel formResp = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        formResp.setOpaque(false);
        formResp.add(new JLabel("Respuesta oficial:"));
        formResp.add(txtContestacion);
        JButton btnResponder = UITheme.createButton("Publicar Contestación", UITheme.EMERALD);
        btnResponder.addActionListener(e -> responderSeleccionada());
        formResp.add(btnResponder);
        rightCard.add(formResp, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftCard, rightCard);
        split.setResizeWeight(0.45);
        split.setBorder(null);
        split.setOpaque(false);
        add(split, BorderLayout.CENTER);
    }

    /**
     * Actualiza el selector de dueños y la vista de benchmarking usando la instantánea BI actual.
     *
     * @param snap Instantánea {@link BIDashboardSnapshot} actual.
     */
    public void refrescar(BIDashboardSnapshot snap) {
        this.ultimoSnapshot = snap;
        actualizando = true;
        try {
            String prev = (String) cmbDuenos.getSelectedItem();
            Dueño[] duenos = controller.obtenerDuenos();
            cmbDuenos.removeAllItems();
            for (Dueño d : duenos) {
                cmbDuenos.addItem(d.getNick());
            }
            if (prev != null) {
                cmbDuenos.setSelectedItem(prev);
            }
        } catch (Exception ignored) {
        } finally {
            actualizando = false;
        }
        recargarCartera();
    }

    private void recargarCartera() {
        modeloLocales.setRowCount(0);
        modeloReviews.setRowCount(0);
        reviewsMostradas.clear();
        String nick = (String) cmbDuenos.getSelectedItem();
        if (nick == null) {
            return;
        }

        try {
            Local[] localesDueno = controller.obtenerLocalesDeDueno(nick);
            Map<Local, LocalKPISummary> mapaKpi = new HashMap<>();
            Map<String, Float> mediaCiudadMap = new HashMap<>();
            if (ultimoSnapshot != null) {
                for (LocalKPISummary k : ultimoSnapshot.getRankingLocales()) {
                    mapaKpi.put(k.getLocal(), k);
                }
                for (CityOLAPSlice c : ultimoSnapshot.getCuboCiudades()) {
                    mediaCiudadMap.put(c.getCiudad().toLowerCase(Locale.ROOT), c.getValoracionMedia());
                }
            }

            float sumaNotasBruta = 0f;
            int totalRevs = 0;
            float sumaNotasLimpia = 0f;
            int totalRevsLimpias = 0;
            int pendientes = 0;

            for (Local l : localesDueno) {
                LocalKPISummary kpi = mapaKpi.get(l);
                String ciudad = l.getDireccion() != null ? l.getDireccion().getLocalidad() : "-";
                float mediaLoc = kpi != null ? kpi.getMediaLimpia() : 0f;
                float mediaCiu = mediaCiudadMap.getOrDefault(ciudad.toLowerCase(Locale.ROOT), 0f);
                float diff = mediaLoc - mediaCiu;
                String diffStr = String.format(Locale.US, "%+.2f", diff);

                if (kpi != null && kpi.getNumReviewsLimpias() > 0) {
                    sumaNotasLimpia += kpi.getMediaLimpia() * kpi.getNumReviewsLimpias();
                    totalRevsLimpias += kpi.getNumReviewsLimpias();
                }

                modeloLocales.addRow(new Object[]{
                    l.getNombre(),
                    ciudad,
                    String.format(Locale.US, "%.2f ★", mediaLoc),
                    String.format(Locale.US, "%.2f ★", mediaCiu),
                    diffStr,
                    kpi != null ? kpi.getNumReservas() : 0,
                    kpi != null ? kpi.getAlertasFraude() : 0
                });

                Review[] revs = controller.obtenerReviewsDeLocal(l);
                for (Review r : revs) {
                    reviewsMostradas.add(r);
                    totalRevs++;
                    sumaNotasBruta += r.getValoracion();
                    Contestacion c = controller.obtenerContestacion(r);
                    if (c == null) {
                        pendientes++;
                    }
                    modeloReviews.addRow(new Object[]{
                        l.getNombre(),
                        r.getCliente() != null ? r.getCliente().getNick() : "-",
                        r.getValoracion() + " ★",
                        r.getFechaVisita(),
                        r.getComentario(),
                        c != null ? c.getComentario() : "(Pendiente de contestar)"
                    });
                }
            }

            float mediaBrutaCartera = totalRevs > 0 ? (sumaNotasBruta / totalRevs) : 0f;
            float mediaLimpiaCartera = totalRevsLimpias > 0
                    ? (sumaNotasLimpia / totalRevsLimpias)
                    : mediaBrutaCartera;

            valLocales.setText(String.valueOf(localesDueno.length));
            valMedia.setText(String.format(Locale.US, "%.2f ★", mediaLimpiaCartera));
            subMedia.setText(totalRevs > 0
                    ? String.format(Locale.US, "Limpia (Bruta: %.2f ★)", mediaBrutaCartera)
                    : "Reputación limpia");
            valReviews.setText(String.valueOf(totalRevs));
            valPendientes.setText(String.valueOf(pendientes));
            valPendientes.setForeground(pendientes > 0 ? UITheme.AMBER : UITheme.EMERALD);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error cargando cartera del dueño: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void responderSeleccionada() {
        String nick = (String) cmbDuenos.getSelectedItem();
        int viewRow = tablaReviews.getSelectedRow();
        if (nick == null || viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Selecciona una review de la tabla para contestar.",
                    "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String texto = txtContestacion.getText().trim();
        if (texto.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Escribe un texto para la contestación oficial.",
                    "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = tablaReviews.convertRowIndexToModel(viewRow);
        if (modelRow >= 0 && modelRow < reviewsMostradas.size()) {
            try {
                boolean ok = controller.responderReviewDueno(nick, reviewsMostradas.get(modelRow), texto);
                if (ok) {
                    txtContestacion.setText("");
                    JOptionPane.showMessageDialog(this, "Contestación registrada correctamente.",
                            "Éxito", JOptionPane.INFORMATION_MESSAGE);
                    onDataChanged.run();
                } else {
                    JOptionPane.showMessageDialog(this,
                            "No se pudo contestar (la review ya tiene contestación o el dueño no es titular del local).",
                            "Validación de negocio", JOptionPane.WARNING_MESSAGE);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error al publicar contestación: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
