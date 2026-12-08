package GSILabs.view;

import GSILabs.BModel.Bar;
import GSILabs.BModel.Dueño;
import GSILabs.BModel.Local;
import GSILabs.BModel.Pub;
import GSILabs.BModel.Restaurante;
import GSILabs.connect.BusinessServer;
import GSILabs.controller.GSIController;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

/**
 * Pestaña 5 de la suite gráfica: <b>Catálogo Integral, Interoperabilidad y Conexión RMI</b>.
 *
 * <p>Permite explorar y filtrar todos los locales del sistema con ficha detallada,
 * gestionar la conexión en vivo a un servidor distribuido {@link BusinessServer} vía Java RMI,
 * importar hojas de cálculo ODS (P02), cargar/guardar persistencia XML (P03) y exportar
 * informes ejecutivos en ODS, JSON, CSV y XML (P05) usando siempre rutas relativas.
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class SystemExplorerPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient GSIController controller;
    private final transient Runnable onDataChanged;

    private final transient JTextField txtBuscar = new JTextField(16);
    private final transient JComboBox<String> cmbTipo = new JComboBox<>(new String[]{"Todos", "Bar", "Restaurante", "Pub"});
    private final transient DefaultTableModel modeloCatalogo;
    private final transient JTable tablaCatalogo;
    private final transient JTextArea txtFichaLocal = new JTextArea(6, 30);

    private final transient JTextField txtHost = new JTextField("localhost", 14);
    private final transient JTextField txtPuerto = new JTextField(String.valueOf(BusinessServer.DEFAULT_PORT), 6);
    private final transient JTextField txtTag = new JTextField(BusinessServer.INTELLIGENCE_GATEWAY_TAG, 16);
    private final transient JLabel lblEstadoRmi = new JLabel("MODO LOCAL AUTÓNOMO");
    private final transient JTextArea txtLogIO = new JTextArea(5, 28);

    private transient Local[] todosLosLocales = new Local[0];
    private final transient List<Local> localesFiltrados = new ArrayList<>();

    /**
     * Construye el panel de catálogo, interoperabilidad y gestión de conexión RMI.
     *
     * @param controller    Controlador MVC dual.
     * @param onDataChanged Callback global de refresco.
     */
    public SystemExplorerPanel(GSIController controller, Runnable onDataChanged) {
        this.controller = controller;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(12, 12));
        setBackground(UITheme.BG_CANVAS);
        setBorder(new EmptyBorder(12, 14, 12, 14));

        // Columna izquierda: Catálogo filtrable + Ficha del local
        JPanel leftCard = UITheme.createCard("Catálogo Completo de Locales y Buscador Instantáneo");
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filterBar.setOpaque(false);
        filterBar.add(new JLabel("Buscar:"));
        txtBuscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                aplicarFiltroCatalogo();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                aplicarFiltroCatalogo();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                aplicarFiltroCatalogo();
            }
        });
        filterBar.add(txtBuscar);
        filterBar.add(new JLabel("Tipo:"));
        cmbTipo.addActionListener(e -> aplicarFiltroCatalogo());
        filterBar.add(cmbTipo);

        modeloCatalogo = new DefaultTableModel(
                new String[]{"Nombre", "Tipo", "Ciudad", "Provincia", "Dirección"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tablaCatalogo = new JTable(modeloCatalogo);
        UITheme.styleTable(tablaCatalogo);
        tablaCatalogo.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mostrarFichaLocal();
            }
        });

        txtFichaLocal.setEditable(false);
        txtFichaLocal.setLineWrap(true);
        txtFichaLocal.setWrapStyleWord(true);
        txtFichaLocal.setFont(UITheme.FONT_BODY);
        txtFichaLocal.setForeground(UITheme.TEXT_PRIMARY);
        txtFichaLocal.setBackground(new Color(248, 250, 252));
        txtFichaLocal.setBorder(new EmptyBorder(8, 10, 8, 10));

        JPanel leftBody = new JPanel(new BorderLayout(0, 8));
        leftBody.setOpaque(false);
        leftBody.add(filterBar, BorderLayout.NORTH);
        leftBody.add(UITheme.wrapScroll(tablaCatalogo), BorderLayout.CENTER);
        leftBody.add(UITheme.wrapScroll(txtFichaLocal), BorderLayout.SOUTH);
        leftCard.add(leftBody, BorderLayout.CENTER);

        // Columna derecha: Conexión RMI + Interoperabilidad P02/P03/P05
        JPanel rightCol = new JPanel(new BorderLayout(0, 10));
        rightCol.setOpaque(false);

        JPanel rmiCard = UITheme.createCard("Conexión Distribuida Java RMI (Integración Práctica 04)");
        JPanel rmiForm = new JPanel(new GridBagLayout());
        rmiForm.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        g.gridx = 0; g.gridy = 0; g.weightx = 0; rmiForm.add(new JLabel("Host servidor:"), g);
        g.gridx = 1; g.weightx = 1; rmiForm.add(txtHost, g);
        g.gridx = 2; g.weightx = 0; rmiForm.add(new JLabel("Puerto:"), g);
        g.gridx = 3; g.weightx = 0.4; rmiForm.add(txtPuerto, g);

        g.gridx = 0; g.gridy = 1; g.weightx = 0; rmiForm.add(new JLabel("Tag RMI:"), g);
        g.gridx = 1; g.gridwidth = 3; g.weightx = 1; rmiForm.add(txtTag, g);

        JPanel rmiBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        rmiBtns.setOpaque(false);
        JButton btnConectar = UITheme.createButton("Conectar a BusinessServer", UITheme.ACCENT_BLUE);
        btnConectar.addActionListener(e -> conectarRMI());
        JButton btnLocal = UITheme.createSecondaryButton("Volver a Modo Local");
        btnLocal.addActionListener(e -> {
            controller.volverAModoLocal();
            registrarLog("Conmutado a Modo Local Autónomo.");
            onDataChanged.run();
        });
        rmiBtns.add(btnConectar);
        rmiBtns.add(btnLocal);

        g.gridx = 0; g.gridy = 2; g.gridwidth = 4;
        rmiForm.add(rmiBtns, g);

        lblEstadoRmi.setFont(UITheme.FONT_BOLD);
        lblEstadoRmi.setForeground(UITheme.NAVY_MID);
        g.gridy = 3;
        rmiForm.add(lblEstadoRmi, g);
        rmiCard.add(rmiForm, BorderLayout.CENTER);

        JPanel ioCard = UITheme.createCard("Interoperabilidad: ODS (P02), XML (P03) y Exportación BI (P05)");
        JPanel ioGrid = new JPanel(new GridLayout(3, 3, 8, 8));
        ioGrid.setOpaque(false);

        JButton btnImpOds = UITheme.createSecondaryButton("Importar Bares ODS");
        btnImpOds.addActionListener(e -> importarODS());
        JButton btnLoadXml = UITheme.createSecondaryButton("Cargar Sistema XML");
        btnLoadXml.addActionListener(e -> cargarXML());
        JButton btnSaveXml = UITheme.createSecondaryButton("Guardar Sistema XML");
        btnSaveXml.addActionListener(e -> guardarXML());

        JButton btnDemoP05 = UITheme.createSecondaryButton("Cargar Demo BI (P05)");
        btnDemoP05.addActionListener(e -> {
            controller.cargarEscenarioEnriquecidoLocal();
            registrarLog("Cargado escenario enriquecido multi-ciudad (12 locales, 11 clientes, 4 dueños).");
            onDataChanged.run();
        });
        JButton btnDemoP04 = UITheme.createSecondaryButton("Cargar Base P04");
        btnDemoP04.addActionListener(e -> {
            controller.cargarEscenarioP04Local();
            registrarLog("Cargado escenario estándar de BusinessServer (P04).");
            onDataChanged.run();
        });
        JButton btnExpOds = UITheme.createButton("Exportar BI → ODS", UITheme.EMERALD);
        btnExpOds.addActionListener(e -> exportarBI("ODS", "informe_BI_Gr02.ods"));

        JButton btnExpJson = UITheme.createButton("Exportar BI → JSON", UITheme.ACCENT_BLUE);
        btnExpJson.addActionListener(e -> exportarBI("JSON", "informe_BI_Gr02.json"));
        JButton btnExpCsv = UITheme.createButton("Exportar BI → CSV", UITheme.NAVY_MID);
        btnExpCsv.addActionListener(e -> exportarBI("CSV", "ranking_BI_Gr02.csv"));
        JButton btnExpXml = UITheme.createButton("Exportar BI → XML", UITheme.AMBER);
        btnExpXml.addActionListener(e -> exportarBI("XML", "auditoria_BI_Gr02.xml"));

        ioGrid.add(btnImpOds);
        ioGrid.add(btnLoadXml);
        ioGrid.add(btnSaveXml);
        ioGrid.add(btnDemoP05);
        ioGrid.add(btnDemoP04);
        ioGrid.add(btnExpOds);
        ioGrid.add(btnExpJson);
        ioGrid.add(btnExpCsv);
        ioGrid.add(btnExpXml);

        txtLogIO.setEditable(false);
        txtLogIO.setFont(UITheme.FONT_SMALL);
        txtLogIO.setForeground(UITheme.TEXT_PRIMARY);
        txtLogIO.setBackground(new Color(248, 250, 252));
        txtLogIO.setText("Historial de operaciones de interoperabilidad y red listo.\n");

        JPanel ioBody = new JPanel(new BorderLayout(0, 8));
        ioBody.setOpaque(false);
        ioBody.add(ioGrid, BorderLayout.NORTH);
        ioBody.add(UITheme.wrapScroll(txtLogIO), BorderLayout.CENTER);
        ioCard.add(ioBody, BorderLayout.CENTER);

        rightCol.add(rmiCard, BorderLayout.NORTH);
        rightCol.add(ioCard, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftCard, rightCol);
        split.setResizeWeight(0.50);
        split.setBorder(null);
        split.setOpaque(false);
        add(split, BorderLayout.CENTER);
    }

    /**
     * Refresca el catálogo de locales y el indicador de estado RMI.
     */
    public void refrescar() {
        lblEstadoRmi.setText("Estado: " + controller.getEstadoConexionTexto());
        lblEstadoRmi.setForeground(controller.isModoRemoto() ? UITheme.EMERALD : UITheme.NAVY_MID);
        try {
            todosLosLocales = controller.obtenerTodosLosLocales();
            aplicarFiltroCatalogo();
        } catch (Exception ex) {
            txtFichaLocal.setText("Error al recuperar catálogo: " + ex.getMessage());
        }
    }

    private void aplicarFiltroCatalogo() {
        String query = txtBuscar.getText() != null ? txtBuscar.getText().trim().toLowerCase(Locale.ROOT) : "";
        String tipoSel = (String) cmbTipo.getSelectedItem();

        localesFiltrados.clear();
        modeloCatalogo.setRowCount(0);

        for (Local l : todosLosLocales) {
            String tipo = l.getClass().getSimpleName();
            if (tipoSel != null && !"Todos".equals(tipoSel) && !tipoSel.equalsIgnoreCase(tipo)) {
                continue;
            }
            String ciudad = l.getDireccion() != null ? l.getDireccion().getLocalidad() : "";
            String prov = l.getDireccion() != null ? l.getDireccion().getProvincia() : "";
            String calle = l.getDireccion() != null
                    ? (l.getDireccion().getCalle() + " " + l.getDireccion().getNumero()) : "";

            if (!query.isEmpty()) {
                String textoCompleto = (l.getNombre() + " " + ciudad + " " + prov + " " + calle).toLowerCase(Locale.ROOT);
                if (!textoCompleto.contains(query)) {
                    continue;
                }
            }
            localesFiltrados.add(l);
            modeloCatalogo.addRow(new Object[]{l.getNombre(), tipo, ciudad, prov, calle});
        }
        if (!localesFiltrados.isEmpty()) {
            tablaCatalogo.setRowSelectionInterval(0, 0);
            mostrarFichaLocal();
        } else {
            txtFichaLocal.setText("No se encontraron locales que coincidan con el criterio de búsqueda.");
        }
    }

    private void mostrarFichaLocal() {
        int viewRow = tablaCatalogo.getSelectedRow();
        if (viewRow < 0 || localesFiltrados.isEmpty()) {
            return;
        }
        int modelRow = tablaCatalogo.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= localesFiltrados.size()) {
            return;
        }
        Local l = localesFiltrados.get(modelRow);
        StringBuilder sb = new StringBuilder();
        sb.append(l.getNombre()).append(" [").append(l.getClass().getSimpleName()).append("]\n");
        if (l.getDireccion() != null) {
            sb.append("Dirección: ").append(l.getDireccion().getCalle()).append(" ")
                    .append(l.getDireccion().getNumero()).append(", ")
                    .append(l.getDireccion().getLocalidad()).append(" (")
                    .append(l.getDireccion().getProvincia()).append(")\n");
        }
        sb.append("Descripción: ").append(l.getDescripcion() != null ? l.getDescripcion() : "").append("\n");
        if (l instanceof Bar) {
            sb.append("Especialidades: ").append(((Bar) l).getEspecialidades()).append("\n");
        } else if (l instanceof Restaurante) {
            Restaurante r = (Restaurante) l;
            sb.append(String.format(Locale.US, "Precio estimado: %.2f € | Aforo total: %d | Máx. por mesa: %d\n",
                    r.getPrecioEstimado(), r.getCapacidadMaximaTotal(), r.getCapacidadMaximaMesa()));
        } else if (l instanceof Pub) {
            Pub p = (Pub) l;
            sb.append("Horario nocturno: ").append(p.getHoraApertura()).append(" – ").append(p.getHoraClausura()).append("\n");
        }
        try {
            Dueño[] duenos = controller.obtenerDuenosDeLocal(l);
            sb.append("Propietarios: ");
            if (duenos.length == 0) {
                sb.append("Sin propietario asignado");
            } else {
                for (int i = 0; i < duenos.length; i++) {
                    if (i > 0) {
                        sb.append(", ");
                    }
                    sb.append(duenos[i].getNick());
                }
            }
        } catch (Exception ignored) {
        }
        txtFichaLocal.setText(sb.toString());
        txtFichaLocal.setCaretPosition(0);
    }

    private void conectarRMI() {
        try {
            int puerto = Integer.parseInt(txtPuerto.getText().trim());
            controller.conectarRMI(txtHost.getText().trim(), puerto, txtTag.getText().trim());
            registrarLog("Conectado correctamente por RMI a " + controller.getEstadoConexionTexto());
            onDataChanged.run();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo conectar al servidor RMI.\nVerifica que BusinessServer está ejecutándose.\nDetalle: "
                            + ex.getMessage(),
                    "Error de conexión RMI", JOptionPane.ERROR_MESSAGE);
            registrarLog("Fallo de conexión RMI: " + ex.getMessage());
        }
    }

    private void importarODS() {
        if (controller.isModoRemoto()) {
            JOptionPane.showMessageDialog(this,
                    "La importación directa de ficheros ODS está disponible en Modo Local.",
                    "Modo Remoto", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JFileChooser fc = new JFileChooser(new File("."));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            int importados = controller.importarBaresODS(fc.getSelectedFile());
            registrarLog("Importación ODS (" + fc.getSelectedFile().getName() + "): " + importados + " bar(es) añadidos.");
            onDataChanged.run();
        }
    }

    private void cargarXML() {
        if (controller.isModoRemoto()) {
            JOptionPane.showMessageDialog(this,
                    "La carga directa de ficheros XML está disponible en Modo Local.",
                    "Modo Remoto", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JFileChooser fc = new JFileChooser(new File("."));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            boolean ok = controller.cargarSistemaXML(fc.getSelectedFile());
            registrarLog("Carga XML (" + fc.getSelectedFile().getName() + "): " + (ok ? "ÉXITO" : "FALLO"));
            if (!ok) {
                JOptionPane.showMessageDialog(this,
                        "El fichero XML no es válido; se ha preservado el estado previo del sistema.",
                        "Error XML", JOptionPane.WARNING_MESSAGE);
            }
            onDataChanged.run();
        }
    }

    private void guardarXML() {
        if (controller.isModoRemoto()) {
            JOptionPane.showMessageDialog(this,
                    "El guardado directo de BusinessSystem a XML está disponible en Modo Local.",
                    "Modo Remoto", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JFileChooser fc = new JFileChooser(new File("."));
        fc.setSelectedFile(new File("exports", "sistema_Gr02.xml"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            boolean ok = controller.guardarSistemaXML(fc.getSelectedFile());
            registrarLog("Guardado XML (" + fc.getSelectedFile().getName() + "): " + (ok ? "OK" : "ERROR"));
        }
    }

    /**
     * Lanza el diálogo de exportación multi-formato y genera el informe BI.
     *
     * @param formato       Formato objetivo ({@code ODS}, {@code JSON}, {@code CSV}, {@code XML}).
     * @param nombreDefecto Nombre sugerido por defecto dentro de la carpeta relativa {@code exports/}.
     */
    public void exportarBI(String formato, String nombreDefecto) {
        JFileChooser fc = new JFileChooser(new File("."));
        fc.setSelectedFile(new File("exports", nombreDefecto));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                boolean ok = controller.exportarInformeBI(formato, fc.getSelectedFile());
                registrarLog("Exportación BI " + formato + " (" + fc.getSelectedFile().getName() + "): "
                        + (ok ? "CORRECTA" : "ERROR"));
                if (ok) {
                    JOptionPane.showMessageDialog(this,
                            "Informe " + formato + " generado correctamente:\n" + fc.getSelectedFile().getName(),
                            "Exportación completada", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this, "No se pudo generar el informe " + formato + ".",
                            "Error de exportación", JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error al exportar informe " + formato + ": " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void registrarLog(String linea) {
        txtLogIO.append("• " + linea + "\n");
        txtLogIO.setCaretPosition(txtLogIO.getDocument().getLength());
    }
}
