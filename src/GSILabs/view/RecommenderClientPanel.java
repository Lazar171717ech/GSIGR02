package GSILabs.view;

import GSILabs.BModel.Cliente;
import GSILabs.BModel.Local;
import GSILabs.BModel.Reserva;
import GSILabs.BModel.Reservable;
import GSILabs.controller.GSIController;
import GSILabs.intelligence.RecommendationItem;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Pestaña 2 de la suite gráfica: <b>Portal Cliente, Recomendador Híbrido y Reservas (CRM / SR)</b>.
 *
 * <p>Permite seleccionar un cliente o dar de alta uno nuevo, consultar recomendaciones
 * personalizadas explicadas con escudo antifraude opcional, publicar nuevas reviews
 * y gestionar reservas futuras con validación de negocio en tiempo real.
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class RecommenderClientPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient GSIController controller;
    private final transient Runnable onDataChanged;

    private final transient JComboBox<String> cmbClientes = new JComboBox<>();
    private final transient JComboBox<String> cmbCiudades = new JComboBox<>();
    private final transient JCheckBox chkEscudoFraude = new JCheckBox("Escudo Antifraude (excluir sospechosas)", true);

    private final transient DefaultTableModel modeloRecs;
    private final transient JTable tablaRecs;
    private final transient JTextArea txtExplicacion = new JTextArea(4, 30);

    private final transient JComboBox<LocalComboItem> cmbLocalReview = new JComboBox<>();
    private final transient JSpinner spnNota = new JSpinner(new SpinnerNumberModel(5, 0, 5, 1));
    private final transient JTextField txtFechaVisita = new JTextField(LocalDate.now().toString(), 10);
    private final transient JTextField txtComentario = new JTextField(20);

    private final transient JComboBox<LocalComboItem> cmbLocalReserva = new JComboBox<>();
    private final transient JTextField txtFechaReserva = new JTextField(LocalDate.now().plusDays(3).toString(), 10);
    private final transient JTextField txtHoraReserva = new JTextField("21:00", 6);

    private final transient DefaultTableModel modeloReservas;
    private final transient JTable tablaReservas;

    private transient List<RecommendationItem> ultimasRecs = new ArrayList<>();
    private transient Reserva[] reservasActuales = new Reserva[0];
    private transient boolean actualizandoCombos = false;

    /**
     * Construye el portal inteligente de cliente.
     *
     * @param controller    Controlador MVC dual (Local/RMI).
     * @param onDataChanged Callback invocado cuando se crea una review, reserva o cliente.
     */
    public RecommenderClientPanel(GSIController controller, Runnable onDataChanged) {
        this.controller = controller;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(12, 12));
        setBackground(UITheme.BG_CANVAS);
        setBorder(new EmptyBorder(12, 14, 12, 14));

        // Barra superior de filtros del recomendador
        JPanel topBar = UITheme.createCard(null);
        topBar.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 4));
        topBar.add(new JLabel("Cliente activo:"));
        cmbClientes.setFont(UITheme.FONT_BOLD);
        cmbClientes.addActionListener(e -> {
            if (!actualizandoCombos) {
                recargarRecomendacionesYReservas();
            }
        });
        topBar.add(cmbClientes);

        JButton btnNuevoCliente = UITheme.createSecondaryButton("+ Nuevo Cliente");
        btnNuevoCliente.addActionListener(e -> abrirDialogoNuevoCliente());
        topBar.add(btnNuevoCliente);

        topBar.add(new JLabel("Ciudad:"));
        cmbCiudades.addActionListener(e -> {
            if (!actualizandoCombos) {
                recargarRecomendacionesYReservas();
            }
        });
        topBar.add(cmbCiudades);

        chkEscudoFraude.setOpaque(false);
        chkEscudoFraude.setFont(UITheme.FONT_BODY);
        chkEscudoFraude.addActionListener(e -> recargarRecomendacionesYReservas());
        topBar.add(chkEscudoFraude);

        JButton btnRecalcular = UITheme.createButton("Generar Recomendaciones", UITheme.ACCENT_BLUE);
        btnRecalcular.addActionListener(e -> recargarRecomendacionesYReservas());
        topBar.add(btnRecalcular);

        add(topBar, BorderLayout.NORTH);

        // Panel izquierdo: Recomendaciones personalizadas + explicación
        JPanel leftPanel = UITheme.createCard("Recomendaciones Personalizadas (Motor Híbrido: Colaborativo + Contenido + Edad)");
        modeloRecs = new DefaultTableModel(
                new String[]{"Local", "Tipo", "Ciudad", "Predicción ★", "Confianza", "Estrategia"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tablaRecs = new JTable(modeloRecs);
        UITheme.styleTable(tablaRecs);
        int[] anchosRecs = {140, 80, 75, 85, 70, 175};
        for (int i = 0; i < anchosRecs.length; i++) {
            tablaRecs.getColumnModel().getColumn(i).setPreferredWidth(anchosRecs[i]);
        }
        tablaRecs.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mostrarExplicacionSeleccionada();
            }
        });
        leftPanel.add(UITheme.wrapScroll(tablaRecs), BorderLayout.CENTER);

        txtExplicacion.setEditable(false);
        txtExplicacion.setLineWrap(true);
        txtExplicacion.setWrapStyleWord(true);
        txtExplicacion.setFont(UITheme.FONT_BODY);
        txtExplicacion.setForeground(UITheme.TEXT_PRIMARY);
        txtExplicacion.setBackground(new Color(248, 250, 252));
        txtExplicacion.setBorder(new EmptyBorder(8, 10, 8, 10));
        JPanel expBox = new JPanel(new BorderLayout(0, 4));
        expBox.setOpaque(false);
        JLabel lblExp = new JLabel("Explicación de la recomendación seleccionada:");
        lblExp.setFont(UITheme.FONT_BOLD);
        lblExp.setForeground(UITheme.NAVY_DARK);
        expBox.add(lblExp, BorderLayout.NORTH);
        expBox.add(UITheme.wrapScroll(txtExplicacion), BorderLayout.CENTER);
        leftPanel.add(expBox, BorderLayout.SOUTH);

        // Panel derecho: Publicar Review + Reservas del cliente
        JPanel rightPanel = new JPanel(new BorderLayout(0, 10));
        rightPanel.setOpaque(false);

        JPanel reviewCard = UITheme.createCard("Publicar Nueva Review");
        JPanel formRev = new JPanel(new GridBagLayout());
        formRev.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 4, 4, 4);
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.anchor = GridBagConstraints.WEST;

        gc.gridx = 0; gc.gridy = 0; gc.weightx = 0;
        formRev.add(new JLabel("Local:"), gc);
        gc.gridx = 1; gc.gridwidth = 3; gc.weightx = 1;
        formRev.add(cmbLocalReview, gc);

        gc.gridwidth = 1; gc.gridx = 0; gc.gridy = 1; gc.weightx = 0;
        formRev.add(new JLabel("Valoración (0–5):"), gc);
        gc.gridx = 1; gc.weightx = 0.3;
        formRev.add(spnNota, gc);
        gc.gridx = 2; gc.weightx = 0;
        formRev.add(new JLabel("Visita (AAAA-MM-DD):"), gc);
        gc.gridx = 3; gc.weightx = 0.7;
        formRev.add(txtFechaVisita, gc);

        gc.gridx = 0; gc.gridy = 2; gc.weightx = 0;
        formRev.add(new JLabel("Comentario:"), gc);
        gc.gridx = 1; gc.gridwidth = 3; gc.weightx = 1;
        formRev.add(txtComentario, gc);

        JButton btnPublicar = UITheme.createButton("Publicar Review", UITheme.EMERALD);
        btnPublicar.addActionListener(e -> publicarReview());
        gc.gridx = 0; gc.gridy = 3; gc.gridwidth = 4; gc.fill = GridBagConstraints.NONE; gc.anchor = GridBagConstraints.EAST;
        formRev.add(btnPublicar, gc);

        reviewCard.add(formRev, BorderLayout.CENTER);

        JPanel reservaCard = UITheme.createCard("Reservas del Cliente (Locales Reservables)");
        JPanel reservaBody = new JPanel(new BorderLayout(0, 6));
        reservaBody.setOpaque(false);

        JPanel formRes = new JPanel(new GridBagLayout());
        formRes.setOpaque(false);
        GridBagConstraints gr = new GridBagConstraints();
        gr.insets = new Insets(3, 4, 3, 4);
        gr.fill = GridBagConstraints.HORIZONTAL;
        gr.anchor = GridBagConstraints.WEST;

        gr.gridx = 0; gr.gridy = 0; gr.weightx = 0;
        formRes.add(new JLabel("Local:"), gr);
        gr.gridx = 1; gr.gridwidth = 4; gr.weightx = 1;
        formRes.add(cmbLocalReserva, gr);

        gr.gridwidth = 1; gr.gridy = 1;
        gr.gridx = 0; gr.weightx = 0;
        formRes.add(new JLabel("Fecha:"), gr);
        gr.gridx = 1; gr.weightx = 0.5;
        formRes.add(txtFechaReserva, gr);
        gr.gridx = 2; gr.weightx = 0;
        formRes.add(new JLabel("Hora:"), gr);
        gr.gridx = 3; gr.weightx = 0.3;
        formRes.add(txtHoraReserva, gr);
        gr.gridx = 4; gr.weightx = 0; gr.fill = GridBagConstraints.NONE;
        JButton btnReservar = UITheme.createButton("Reservar", UITheme.ACCENT_BLUE);
        btnReservar.addActionListener(e -> crearReserva());
        formRes.add(btnReservar, gr);
        reservaBody.add(formRes, BorderLayout.NORTH);

        modeloReservas = new DefaultTableModel(new String[]{"Local", "Ciudad", "Fecha", "Hora", "Dto.%"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tablaReservas = new JTable(modeloReservas);
        UITheme.styleTable(tablaReservas);
        reservaBody.add(UITheme.wrapScroll(tablaReservas), BorderLayout.CENTER);

        JPanel cancelRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 2));
        cancelRow.setOpaque(false);
        JButton btnCancelarRes = UITheme.createButton("Cancelar Reserva Seleccionada", UITheme.CRIMSON);
        btnCancelarRes.addActionListener(e -> cancelarReservaSeleccionada());
        cancelRow.add(btnCancelarRes);
        reservaBody.add(cancelRow, BorderLayout.SOUTH);

        reservaCard.add(reservaBody, BorderLayout.CENTER);

        rightPanel.add(reviewCard, BorderLayout.NORTH);
        rightPanel.add(reservaCard, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, rightPanel);
        split.setResizeWeight(0.55);
        split.setBorder(null);
        split.setOpaque(false);
        add(split, BorderLayout.CENTER);
    }

    /**
     * Recarga los selectores de clientes, ciudades y locales y recalcula recomendaciones.
     */
    public void refrescar() {
        actualizandoCombos = true;
        try {
            String clientePrevio = (String) cmbClientes.getSelectedItem();
            String ciudadPrevia = (String) cmbCiudades.getSelectedItem();

            Cliente[] clientes = controller.obtenerClientes();
            Local[] locales = controller.obtenerTodosLosLocales();

            cmbClientes.removeAllItems();
            for (Cliente c : clientes) {
                cmbClientes.addItem(c.getNick());
            }
            if (clientePrevio != null) {
                cmbClientes.setSelectedItem(clientePrevio);
            }

            Set<String> ciudades = new LinkedHashSet<>();
            ciudades.add("Todas las ciudades");
            cmbLocalReview.removeAllItems();
            cmbLocalReserva.removeAllItems();
            for (Local l : locales) {
                LocalComboItem item = new LocalComboItem(l);
                cmbLocalReview.addItem(item);
                if (l instanceof Reservable) {
                    cmbLocalReserva.addItem(item);
                }
                if (l.getDireccion() != null && l.getDireccion().getLocalidad() != null) {
                    ciudades.add(l.getDireccion().getLocalidad());
                }
            }

            cmbCiudades.removeAllItems();
            for (String city : ciudades) {
                cmbCiudades.addItem(city);
            }
            if (ciudadPrevia != null) {
                cmbCiudades.setSelectedItem(ciudadPrevia);
            }
        } catch (Exception ex) {
            txtExplicacion.setText("Error al cargar datos del cliente: " + ex.getMessage());
        } finally {
            actualizandoCombos = false;
        }
        recargarRecomendacionesYReservas();
    }

    private void recargarRecomendacionesYReservas() {
        String nick = (String) cmbClientes.getSelectedItem();
        modeloRecs.setRowCount(0);
        modeloReservas.setRowCount(0);
        ultimasRecs = new ArrayList<>();
        reservasActuales = new Reserva[0];
        if (nick == null) {
            txtExplicacion.setText("Selecciona o registra un cliente para generar recomendaciones.");
            return;
        }
        try {
            String ciudadSel = (String) cmbCiudades.getSelectedItem();
            String filtroCiudad = (ciudadSel == null || "Todas las ciudades".equals(ciudadSel)) ? null : ciudadSel;
            ultimasRecs = controller.recomendarLocales(nick, filtroCiudad, 12, chkEscudoFraude.isSelected());

            for (RecommendationItem item : ultimasRecs) {
                Local l = item.getLocal();
                String ciudad = l.getDireccion() != null ? l.getDireccion().getLocalidad() : "-";
                modeloRecs.addRow(new Object[]{
                    l.getNombre(),
                    l.getClass().getSimpleName(),
                    ciudad,
                    String.format(Locale.US, "%.2f ★", item.getPuntuacionPredicha()),
                    String.format(Locale.US, "%.0f%%", item.getConfianza() * 100f),
                    item.getEstrategiaPrincipal()
                });
            }

            if (!ultimasRecs.isEmpty()) {
                tablaRecs.setRowSelectionInterval(0, 0);
                mostrarExplicacionSeleccionada();
            } else {
                txtExplicacion.setText("El cliente '" + nick + "' ya ha valorado todos los locales disponibles en el filtro actual.");
            }

            reservasActuales = controller.obtenerReservasDeCliente(nick);
            for (Reserva r : reservasActuales) {
                String nom = r.getLocal() instanceof Local ? ((Local) r.getLocal()).getNombre() : "-";
                String ciu = (r.getLocal() instanceof Local && ((Local) r.getLocal()).getDireccion() != null)
                        ? ((Local) r.getLocal()).getDireccion().getLocalidad() : "-";
                modeloReservas.addRow(new Object[]{
                    nom, ciu, r.getFecha(), r.getHora(), String.format(Locale.US, "%.0f%%", r.getDescuento())
                });
            }
        } catch (Exception ex) {
            txtExplicacion.setText("Error al consultar recomendaciones: " + ex.getMessage());
        }
    }

    private void mostrarExplicacionSeleccionada() {
        int viewRow = tablaRecs.getSelectedRow();
        if (viewRow < 0 || ultimasRecs.isEmpty()) {
            return;
        }
        int modelRow = tablaRecs.convertRowIndexToModel(viewRow);
        if (modelRow >= 0 && modelRow < ultimasRecs.size()) {
            RecommendationItem item = ultimasRecs.get(modelRow);
            txtExplicacion.setText(
                    "Local: " + item.getLocal().getNombre()
                            + " | Predicción: " + String.format(Locale.US, "%.2f★", item.getPuntuacionPredicha())
                            + " (Confianza " + String.format(Locale.US, "%.0f%%", item.getConfianza() * 100f) + ")\n"
                            + "Motivo: " + item.getExplicacion());
        }
    }

    private void publicarReview() {
        String nick = (String) cmbClientes.getSelectedItem();
        LocalComboItem locItem = (LocalComboItem) cmbLocalReview.getSelectedItem();
        if (nick == null || locItem == null) {
            JOptionPane.showMessageDialog(this, "Selecciona cliente y local.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            int nota = (Integer) spnNota.getValue();
            LocalDate fecha = LocalDate.parse(txtFechaVisita.getText().trim());
            boolean ok = controller.publicarReviewCliente(nick, locItem.local, nota, txtComentario.getText(), fecha);
            if (ok) {
                txtComentario.setText("");
                JOptionPane.showMessageDialog(this, "Review publicada correctamente.", "Éxito", JOptionPane.INFORMATION_MESSAGE);
                onDataChanged.run();
            } else {
                JOptionPane.showMessageDialog(this,
                        "No se pudo publicar la review (posible duplicado en la misma fecha o datos inválidos).",
                        "Validación de negocio", JOptionPane.WARNING_MESSAGE);
            }
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Formato de fecha inválido (usa AAAA-MM-DD): " + ex.getMessage(),
                    "Error de formato", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al publicar la review: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void crearReserva() {
        String nick = (String) cmbClientes.getSelectedItem();
        LocalComboItem locItem = (LocalComboItem) cmbLocalReserva.getSelectedItem();
        if (nick == null || locItem == null) {
            JOptionPane.showMessageDialog(this, "Selecciona cliente y local reservable.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            LocalDate fecha = LocalDate.parse(txtFechaReserva.getText().trim());
            LocalTime hora = LocalTime.parse(txtHoraReserva.getText().trim());
            boolean ok = controller.registrarReservaCliente(nick, locItem.local, fecha, hora);
            if (ok) {
                JOptionPane.showMessageDialog(this, "Reserva registrada correctamente.", "Éxito", JOptionPane.INFORMATION_MESSAGE);
                onDataChanged.run();
            } else {
                JOptionPane.showMessageDialog(this,
                        "No se pudo crear la reserva (debe ser futura y no duplicar mismo cliente/local/día).",
                        "Validación de negocio", JOptionPane.WARNING_MESSAGE);
            }
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Formato inválido (fecha AAAA-MM-DD, hora HH:MM): " + ex.getMessage(),
                    "Error de formato", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al registrar la reserva: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cancelarReservaSeleccionada() {
        int viewRow = tablaReservas.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Selecciona una reserva para cancelar.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = tablaReservas.convertRowIndexToModel(viewRow);
        if (modelRow >= 0 && modelRow < reservasActuales.length) {
            try {
                if (controller.cancelarReservaCliente(reservasActuales[modelRow])) {
                    JOptionPane.showMessageDialog(this, "Reserva cancelada.", "Información", JOptionPane.INFORMATION_MESSAGE);
                    onDataChanged.run();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error al cancelar reserva: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void abrirDialogoNuevoCliente() {
        JTextField fNick = new JTextField(14);
        JTextField fPass = new JTextField("pass1234", 14);
        JTextField fNac = new JTextField("2001-05-15", 10);
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.anchor = GridBagConstraints.WEST;
        g.gridx = 0; g.gridy = 0; p.add(new JLabel("Nick (mín. 3):"), g);
        g.gridx = 1; p.add(fNick, g);
        g.gridx = 0; g.gridy = 1; p.add(new JLabel("Contraseña:"), g);
        g.gridx = 1; p.add(fPass, g);
        g.gridx = 0; g.gridy = 2; p.add(new JLabel("Nacimiento (AAAA-MM-DD):"), g);
        g.gridx = 1; p.add(fNac, g);

        int res = JOptionPane.showConfirmDialog(this, p, "Alta de Nuevo Cliente",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            try {
                LocalDate nac = LocalDate.parse(fNac.getText().trim());
                boolean ok = controller.registrarNuevoCliente(fNick.getText().trim(), fPass.getText(), nac);
                if (ok) {
                    onDataChanged.run();
                    cmbClientes.setSelectedItem(fNick.getText().trim());
                } else {
                    JOptionPane.showMessageDialog(this,
                            "No se pudo registrar el cliente (nick duplicado, < 3 caracteres o edad < 14 años).",
                            "Validación", JOptionPane.WARNING_MESSAGE);
                }
            } catch (DateTimeParseException ex) {
                JOptionPane.showMessageDialog(this, "Formato de fecha inválido (usa AAAA-MM-DD): " + ex.getMessage(),
                        "Error de formato", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error al registrar el cliente: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private static final class LocalComboItem {
        final Local local;

        LocalComboItem(Local local) {
            this.local = local;
        }

        @Override
        public String toString() {
            String city = local.getDireccion() != null ? " (" + local.getDireccion().getLocalidad() + ")" : "";
            return local.getNombre() + city;
        }
    }
}
