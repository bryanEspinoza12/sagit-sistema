package com.sagit.modulo.incidentes.adaptador.entrada.gui;

import com.sagit.comun.adaptador.entrada.gui.Estilos;
import com.sagit.comun.adaptador.entrada.gui.PuertosGui;
import com.sagit.comun.adaptador.entrada.gui.Tareas;
import com.sagit.comun.adaptador.entrada.gui.VentanaPrincipal;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.usuarios.dominio.Actor;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.JButton;
import javax.swing.JEditorPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;

/** RF05: Centro de aprobación de remediaciones críticas (solo Administrador de TI). */
public class PanelAprobaciones extends JPanel implements VentanaPrincipal.Refrescable {

    private static final long serialVersionUID = 1L;

    private final transient PuertosGui puertos;
    private final transient Actor actor;
    private final ModeloTablaIncidentes modelo = new ModeloTablaIncidentes();
    private final JTable tabla = new JTable(modelo);
    private final JEditorPane detalle = new JEditorPane("text/html", "");
    private final JButton btnAprobar = Estilos.primario("Aprobar y ejecutar");
    private final JButton btnRechazar = Estilos.peligro("Rechazar / escalar");
    private String mostrado;

    public PanelAprobaciones(PuertosGui puertos, Actor actor) {
        super(new BorderLayout(0, 10));
        this.puertos = puertos;
        this.actor = actor;
        setBackground(Estilos.FONDO);
        Estilos.relleno(this, 18);

        JPanel cab = new JPanel(new GridLayout(2, 1));
        cab.setOpaque(false);
        cab.add(Estilos.titulo("Centro de aprobación de acciones críticas"));
        cab.add(Estilos.subtitulo("(1) Seleccione la alerta  →  (2) Revise el diagnóstico  →  (3) Apruebe o rechace con motivo"));
        add(cab, BorderLayout.NORTH);

        Estilos.configurarTabla(tabla);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) mostrarSeleccion();
        });
        detalle.setEditable(false);
        JScrollPane arriba = new JScrollPane(tabla);
        arriba.setPreferredSize(new java.awt.Dimension(400, 170));
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, arriba, new JScrollPane(detalle));
        split.setResizeWeight(0.25);
        add(split, BorderLayout.CENTER);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        btnAprobar.addActionListener(e -> aprobar());
        btnRechazar.addActionListener(e -> rechazar());
        acciones.add(btnRechazar);
        acciones.add(btnAprobar);
        add(acciones, BorderLayout.SOUTH);
        habilitar(false);
    }

    private Incidente seleccionado() {
        int f = tabla.getSelectedRow();
        return f < 0 ? null : modelo.en(tabla.convertRowIndexToModel(f));
    }

    private void habilitar(boolean b) {
        btnAprobar.setEnabled(b);
        btnRechazar.setEnabled(b);
    }

    private void mostrarSeleccion() {
        Incidente i = seleccionado();
        habilitar(i != null);
        if (i == null) {
            detalle.setText("<html><body style='font-family:sans-serif;margin:12px;color:#5B6675'>"
                    + "Seleccione un incidente para revisar su diagnóstico y la acción propuesta.</body></html>");
            mostrado = null;
        } else if (!i.codigo().equals(mostrado)) {
            detalle.setText(DialogoDetalle.html(i));
            detalle.setCaretPosition(0);
            mostrado = i.codigo();
        }
    }

    private void aprobar() {
        Incidente i = seleccionado();
        if (i == null) return;
        String comentario = JOptionPane.showInputDialog(this,
                "<html>¿Aprobar la ejecución de:<br><b>" + i.accion().descripcion() + "</b><br>en " + i.servicioAfectado()
                        + "?<br><br>Comentario (opcional):</html>", "Aprobar acción " + i.codigo(), JOptionPane.QUESTION_MESSAGE);
        if (comentario == null) return;
        Tareas.ejecutar(this, () -> puertos.aprobacion().aprobar(actor, i.codigo(), comentario), r -> {
            JOptionPane.showMessageDialog(this, "Acción aprobada. El agente de ejecución la aplicará y verificará las métricas.",
                    "Aprobado", JOptionPane.INFORMATION_MESSAGE);
            refrescar();
        });
    }

    private void rechazar() {
        Incidente i = seleccionado();
        if (i == null) return;
        JTextArea motivo = new JTextArea(4, 36);
        motivo.setLineWrap(true);
        motivo.setWrapStyleWord(true);
        Object[] contenido = {"<html>El incidente <b>" + i.codigo() + "</b> se escalará al nivel 2.<br>Motivo del rechazo:</html>",
                new JScrollPane(motivo)};
        if (JOptionPane.showConfirmDialog(this, contenido, "Rechazar acción", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE) != JOptionPane.OK_OPTION) return;
        Tareas.ejecutar(this, () -> puertos.aprobacion().rechazar(actor, i.codigo(), motivo.getText()), r -> {
            JOptionPane.showMessageDialog(this, "Acción rechazada. El incidente " + r.codigo() + " fue escalado al nivel 2.",
                    "Rechazado", JOptionPane.INFORMATION_MESSAGE);
            refrescar();
        });
    }

    @Override
    public void refrescar() {
        Incidente sel = seleccionado();
        Tareas.refrescar(() -> puertos.aprobacion().pendientes(actor), lista -> {
            modelo.actualizar(lista);
            if (sel != null && modelo.indiceDe(sel.codigo()) >= 0) {
                int v = tabla.convertRowIndexToView(modelo.indiceDe(sel.codigo()));
                tabla.setRowSelectionInterval(v, v);
            }
            mostrarSeleccion();
        });
    }
}
