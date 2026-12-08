package GSILabs.view;

import GSILabs.BModel.Local;
import GSILabs.controller.GSIController;
import GSILabs.intelligence.AuditAlertLevel;
import GSILabs.intelligence.AuditDecisionRecord;
import GSILabs.intelligence.AuditFinding;
import GSILabs.intelligence.AuditRuleResult;
import GSILabs.intelligence.BIDashboardSnapshot;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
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
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Pestaña 4 de la suite gráfica: <b>Auditoría con Sistema Experto Antifraude (SE)</b>.
 *
 * <p>Materializa visualmente los cuatro componentes de un Sistema Experto vistos en el
 * Tema 4.a: velocímetro de calidad del dato, tabla maestra de inferencias, interfaz de
 * explicación paso a paso de reglas disparadas, controles de retroalimentación humana
 * (confirmar fraude / descartar falso positivo) y tabla de trazabilidad auditable.
 * Además incluye un simulador de inyección de review sintética ({@code insertaReviewFalsa})
 * para demostraciones interactivas en laboratorio.
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class ExpertAuditPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient GSIController controller;
    private final transient Runnable onDataChanged;

    private final transient AnalyticsChartsPanel.VeracityGaugePanel gauge = new AnalyticsChartsPanel.VeracityGaugePanel();
    private final transient JLabel valCriticas = new JLabel("0");
    private final transient JLabel subCriticas = new JLabel("Score >= 75");
    private final transient JLabel valAltas = new JLabel("0");
    private final transient JLabel subAltas = new JLabel("Score 50–74");
    private final transient JLabel valModeradas = new JLabel("0");
    private final transient JLabel subModeradas = new JLabel("Score 25–49");
    private final transient JLabel valReglas = new JLabel("7");
    private final transient JLabel subReglas = new JLabel("Base de conocimiento");

    private final transient JComboBox<LocalItem> cmbLocalDemo = new JComboBox<>();
    private final transient JSpinner spnNotaDemo = new JSpinner(new SpinnerNumberModel(0, 0, 5, 1));

    private final transient DefaultTableModel modeloHallazgos;
    private final transient JTable tablaHallazgos;
    private final transient JTextArea txtExplicacion = new JTextArea(8, 32);
    private final transient JTextField txtOperador = new JTextField("supervisor_gr02", 12);
    private final transient JTextField txtMotivo = new JTextField(18);
    private final transient JButton btnConfirmar = UITheme.createButton("Confirmar Fraude y Eliminar Review", UITheme.CRIMSON);

    private final transient DefaultTableModel modeloHistorial;
    private transient List<AuditFinding> hallazgosActuales = new ArrayList<>();

    /**
     * Construye el panel interactivo del Sistema Experto de Auditoría.
     *
     * @param controller    Controlador MVC dual.
     * @param onDataChanged Callback invocado tras confirmar fraude, descartar alerta o simular inyección.
     */
    public ExpertAuditPanel(GSIController controller, Runnable onDataChanged) {
        this.controller = controller;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(12, 12));
        setBackground(UITheme.BG_CANVAS);
        setBorder(new EmptyBorder(12, 14, 12, 14));

        // Franja superior: Gauge + KPIs + Barra de demostración de inyección
        JPanel topSection = new JPanel(new BorderLayout(10, 8));
        topSection.setOpaque(false);

        JPanel gaugeCard = UITheme.createCard(null);
        gaugeCard.add(gauge, BorderLayout.CENTER);

        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 10, 0));
        kpiRow.setOpaque(false);
        kpiRow.add(UITheme.createKpiCard("Alertas Críticas", valCriticas, subCriticas, UITheme.CRIMSON));
        kpiRow.add(UITheme.createKpiCard("Alertas Altas", valAltas, subAltas, UITheme.AMBER));
        kpiRow.add(UITheme.createKpiCard("Alertas Moderadas", valModeradas, subModeradas, UITheme.ACCENT_BLUE));
        kpiRow.add(UITheme.createKpiCard("Reglas Activas SE", valReglas, subReglas, UITheme.NAVY_MID));

        JPanel demoBar = UITheme.createCard(null);
        demoBar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 2));
        JLabel lblSim = new JLabel("Demostración en vivo P04→P05 (Inyectar review sintética):");
        lblSim.setFont(UITheme.FONT_BOLD);
        lblSim.setForeground(UITheme.NAVY_DARK);
        demoBar.add(lblSim);
        demoBar.add(cmbLocalDemo);
        demoBar.add(new JLabel("Nota:"));
        demoBar.add(spnNotaDemo);
        JButton btnInyectar = UITheme.createButton("Inyectar Review Falsa y Auditar", UITheme.AMBER);
        btnInyectar.addActionListener(e -> inyectarDemo());
        demoBar.add(btnInyectar);

        JPanel rightTop = new JPanel(new BorderLayout(0, 8));
        rightTop.setOpaque(false);
        rightTop.add(kpiRow, BorderLayout.CENTER);
        rightTop.add(demoBar, BorderLayout.SOUTH);

        topSection.add(gaugeCard, BorderLayout.WEST);
        topSection.add(rightTop, BorderLayout.CENTER);
        add(topSection, BorderLayout.NORTH);

        // Centro: Tabla de hallazgos (izq) + Explicación y Retroalimentación Humana (der)
        modeloHallazgos = new DefaultTableModel(
                new String[]{"Tipo", "Cliente", "Local", "Fecha", "Score", "Nivel", "Estado"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tablaHallazgos = new JTable(modeloHallazgos);
        UITheme.styleTable(tablaHallazgos);
        tablaHallazgos.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, col);
                String txt = value != null ? value.toString() : "";
                if (!isSelected) {
                    if ("Crítico".equals(txt)) {
                        c.setBackground(new Color(254, 226, 226));
                        c.setForeground(UITheme.CRIMSON);
                    } else if ("Alto".equals(txt)) {
                        c.setBackground(new Color(254, 243, 199));
                        c.setForeground(UITheme.AMBER);
                    } else if ("Moderado".equals(txt)) {
                        c.setBackground(new Color(219, 234, 254));
                        c.setForeground(UITheme.ACCENT_BLUE);
                    } else {
                        c.setBackground(new Color(220, 252, 231));
                        c.setForeground(new Color(21, 128, 61));
                    }
                }
                setFont(UITheme.FONT_BOLD);
                return c;
            }
        });
        tablaHallazgos.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mostrarExplicacionSeleccionada();
            }
        });

        JPanel findingsCard = UITheme.createCard("Motor de Inferencia — Hallazgos de Auditoría (Ordenados por Riesgo)");
        findingsCard.add(UITheme.wrapScroll(tablaHallazgos), BorderLayout.CENTER);

        JPanel explainCard = UITheme.createCard("Interfaz de Explicación y Retroalimentación Humana");
        txtExplicacion.setEditable(false);
        txtExplicacion.setLineWrap(true);
        txtExplicacion.setWrapStyleWord(true);
        txtExplicacion.setFont(UITheme.FONT_BODY);
        txtExplicacion.setForeground(UITheme.TEXT_PRIMARY);
        txtExplicacion.setBackground(new Color(248, 250, 252));
        txtExplicacion.setBorder(new EmptyBorder(8, 10, 8, 10));
        explainCard.add(UITheme.wrapScroll(txtExplicacion), BorderLayout.CENTER);

        JPanel feedbackBox = new JPanel(new GridLayout(2, 1, 0, 6));
        feedbackBox.setOpaque(false);
        feedbackBox.setBorder(new EmptyBorder(6, 0, 0, 0));

        JPanel metaRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        metaRow.setOpaque(false);
        metaRow.add(new JLabel("Supervisor:"));
        metaRow.add(txtOperador);
        metaRow.add(new JLabel("Motivo:"));
        metaRow.add(txtMotivo);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnRow.setOpaque(false);
        btnConfirmar.addActionListener(e -> resolverSeleccionado(true));
        JButton btnDescartar = UITheme.createButton("Marcar Falso Positivo (Legítima)", UITheme.EMERALD);
        btnDescartar.addActionListener(e -> resolverSeleccionado(false));
        btnRow.add(btnConfirmar);
        btnRow.add(btnDescartar);

        feedbackBox.add(metaRow);
        feedbackBox.add(btnRow);
        explainCard.add(feedbackBox, BorderLayout.SOUTH);

        JSplitPane centerSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, findingsCard, explainCard);
        centerSplit.setResizeWeight(0.55);
        centerSplit.setBorder(null);
        centerSplit.setOpaque(false);

        // Parte inferior: Historial inmutable de trazabilidad
        modeloHistorial = new DefaultTableModel(
                new String[]{"Fecha / Hora", "Operador", "Acción", "Objetivo", "Score Previo", "Justificación"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tblLog = new JTable(modeloHistorial);
        UITheme.styleTable(tblLog);
        JPanel logCard = UITheme.createCard("Registro Inmutable de Auditoría y Supervisión Humana (Trazabilidad RGPD / Tema 4.a)");
        logCard.add(UITheme.wrapScroll(tblLog), BorderLayout.CENTER);

        JSplitPane verticalSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, centerSplit, logCard);
        verticalSplit.setResizeWeight(0.68);
        verticalSplit.setBorder(null);
        verticalSplit.setOpaque(false);
        add(verticalSplit, BorderLayout.CENTER);
    }

    /**
     * Recarga hallazgos del Sistema Experto, velocímetro de veracidad y registro histórico.
     *
     * @param snap Instantánea BI actual para sincronizar la métrica de veracidad.
     */
    public void refrescar(BIDashboardSnapshot snap) {
        if (snap != null) {
            gauge.setPorcentaje(snap.getIndiceVeracidadDatos());
        }
        try {
            Local[] locales = controller.obtenerTodosLosLocales();
            Object prevSel = cmbLocalDemo.getSelectedItem();
            cmbLocalDemo.removeAllItems();
            for (Local l : locales) {
                cmbLocalDemo.addItem(new LocalItem(l));
            }
            if (prevSel != null) {
                for (int i = 0; i < cmbLocalDemo.getItemCount(); i++) {
                    if (cmbLocalDemo.getItemAt(i).toString().equals(prevSel.toString())) {
                        cmbLocalDemo.setSelectedIndex(i);
                        break;
                    }
                }
            }

            hallazgosActuales = controller.auditarSistema();
            modeloHallazgos.setRowCount(0);
            int crit = 0;
            int alt = 0;
            int mod = 0;
            for (AuditFinding f : hallazgosActuales) {
                if (!f.isVerificadaLegitima()) {
                    if (f.getNivel() == AuditAlertLevel.CRITICO) {
                        crit++;
                    } else if (f.getNivel() == AuditAlertLevel.ALTO) {
                        alt++;
                    } else if (f.getNivel() == AuditAlertLevel.MODERADO) {
                        mod++;
                    }
                }
                modeloHallazgos.addRow(new Object[]{
                    f.getTipoObjetivo(),
                    f.getNickCliente(),
                    f.getNombreLocal(),
                    f.getFechaObjetivo(),
                    f.getPuntuacionSospecha() + " / 100",
                    f.getNivel().getEtiqueta(),
                    f.isVerificadaLegitima() ? "Verificada legítima" : (f.getPuntuacionSospecha() >= 25 ? "Pendiente" : "Normal")
                });
            }

            valCriticas.setText(String.valueOf(crit));
            valCriticas.setForeground(crit > 0 ? UITheme.CRIMSON : UITheme.EMERALD);
            valAltas.setText(String.valueOf(alt));
            valModeradas.setText(String.valueOf(mod));

            if (!hallazgosActuales.isEmpty()) {
                tablaHallazgos.setRowSelectionInterval(0, 0);
                mostrarExplicacionSeleccionada();
            } else {
                btnConfirmar.setText("Confirmar Alerta y Eliminar");
                txtExplicacion.setText("No hay elementos auditables en el sistema.");
            }

            modeloHistorial.setRowCount(0);
            for (AuditDecisionRecord rec : controller.obtenerHistorialAuditoria()) {
                modeloHistorial.addRow(new Object[]{
                    rec.getFechaHoraFormateada(),
                    rec.getOperador(),
                    rec.getAccion(),
                    rec.getObjetivoDescripcion(),
                    rec.getPuntuacionPrevia(),
                    rec.getMotivo()
                });
            }
        } catch (Exception ex) {
            txtExplicacion.setText("Error al ejecutar el Sistema Experto: " + ex.getMessage());
        }
    }

    private void mostrarExplicacionSeleccionada() {
        int viewRow = tablaHallazgos.getSelectedRow();
        if (viewRow < 0 || hallazgosActuales.isEmpty()) {
            return;
        }
        int modelRow = tablaHallazgos.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= hallazgosActuales.size()) {
            return;
        }
        AuditFinding f = hallazgosActuales.get(modelRow);
        if (AuditFinding.TIPO_RESERVA.equals(f.getTipoObjetivo()) || f.getReserva() != null) {
            btnConfirmar.setText("Confirmar Anomalía y Cancelar Reserva");
        } else {
            btnConfirmar.setText("Confirmar Fraude y Eliminar Review");
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Entidad auditada: ").append(f.getTipoObjetivo())
                .append(" | Cliente: ").append(f.getNickCliente())
                .append(" | Local: ").append(f.getNombreLocal())
                .append(" (").append(f.getFechaObjetivo()).append(")\n");
        if (f.getReview() != null) {
            sb.append("Valoración: ").append(f.getReview().getValoracion())
                    .append("★ | Comentario: \"").append(f.getReview().getComentario()).append("\"\n");
        } else if (f.getReserva() != null) {
            sb.append("Hora reserva: ").append(f.getReserva().getHora())
                    .append(" | Descuento: ").append(f.getReserva().getDescuento()).append("%\n");
        }
        sb.append("Score acumulado: ").append(f.getPuntuacionSospecha())
                .append("/100 (Nivel ").append(f.getNivel().getEtiqueta().toUpperCase()).append(")\n\n");

        if (f.isVerificadaLegitima()) {
            sb.append("✔ Estado supervisado: Marcada por operador humano como FALSO POSITIVO.\n");
        }
        if (f.getReglasDisparadas().isEmpty()) {
            sb.append("No se ha disparado ninguna regla de sospecha en la Base de Conocimiento.");
        } else {
            sb.append("Reglas disparadas en la inferencia:\n");
            for (AuditRuleResult rr : f.getReglasDisparadas()) {
                sb.append("  • ").append(rr.toString()).append("\n");
            }
        }
        txtExplicacion.setText(sb.toString());
        txtExplicacion.setCaretPosition(0);
    }

    private void resolverSeleccionado(boolean confirmarFraude) {
        int viewRow = tablaHallazgos.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Selecciona primero un hallazgo de la tabla.",
                    "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = tablaHallazgos.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= hallazgosActuales.size()) {
            return;
        }
        AuditFinding f = hallazgosActuales.get(modelRow);
        if (f.getReview() == null && f.getReserva() == null) {
            JOptionPane.showMessageDialog(this,
                    "El hallazgo seleccionado no tiene una entidad editable asociada.",
                    "Información", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            String operador = txtOperador.getText().trim();
            String motivo = txtMotivo.getText().trim();
            boolean ok;
            if (f.getReview() != null) {
                ok = controller.resolverAlertaReview(f.getReview(), confirmarFraude, operador, motivo);
            } else {
                ok = controller.resolverAlertaReserva(f.getReserva(), confirmarFraude, operador, motivo);
            }
            if (ok) {
                txtMotivo.setText("");
                onDataChanged.run();
            } else {
                JOptionPane.showMessageDialog(this, "No se pudo aplicar la decisión sobre la alerta seleccionada.",
                        "Aviso", JOptionPane.WARNING_MESSAGE);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error registrando decisión de auditoría: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void inyectarDemo() {
        LocalItem item = (LocalItem) cmbLocalDemo.getSelectedItem();
        if (item == null) {
            return;
        }
        try {
            int nota = (Integer) spnNotaDemo.getValue();
            boolean ok = controller.inyectarReviewSospechosaDemo(item.local, nota);
            if (ok) {
                onDataChanged.run();
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al inyectar review de demostración: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static final class LocalItem {
        final Local local;

        LocalItem(Local local) {
            this.local = local;
        }

        @Override
        public String toString() {
            return local.getNombre();
        }
    }
}
