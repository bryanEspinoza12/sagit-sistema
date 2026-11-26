package com.sagit.modulo.incidentes.adaptador.entrada.gui;

import com.sagit.modulo.incidentes.puerto.entrada.ConsultaIncidentesUseCase.Filtro;

import com.sagit.comun.adaptador.entrada.gui.Estilos;
import com.sagit.comun.adaptador.entrada.gui.PuertosGui;
import com.sagit.comun.adaptador.entrada.gui.Tareas;
import com.sagit.comun.adaptador.entrada.gui.VentanaPrincipal;
import com.sagit.modulo.incidentes.dominio.EstadoIncidente;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.incidentes.dominio.Severidad;
import com.sagit.modulo.usuarios.dominio.Actor;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * Listado de incidentes (RF07). Para el usuario final muestra solo sus tickets; para el personal de TI
 * muestra todos, con filtros y la acción de resolver manualmente los escalados (RF06).
 */
public class PanelIncidentes extends JPanel implements VentanaPrincipal.Refrescable {

    private static final long serialVersionUID = 1L;

    private final transient PuertosGui puertos;
    private final transient Actor actor;
    private final ModeloTablaIncidentes modelo = new ModeloTablaIncidentes();
    private final JTable tabla = new JTable(modelo);
    private final JComboBox<Object> cboEstado = new JComboBox<>();
    private final JComboBox<Object> cboSeveridad = new JComboBox<>();
    private final JTextField txtBuscar = new JTextField(16);
    private final JLabel lblTotal = Estilos.subtitulo("");

    public PanelIncidentes(PuertosGui puertos, Actor actor, boolean personalTi) {
        super(new BorderLayout(0, 10));
        this.puertos = puertos;
        this.actor = actor;
        setBackground(Estilos.FONDO);
        Estilos.relleno(this, 18);

        JPanel cab = new JPanel(new BorderLayout());
        cab.setOpaque(false);
        JPanel titulos = new JPanel(new java.awt.GridLayout(2, 1));
        titulos.setOpaque(false);
        titulos.add(Estilos.titulo(personalTi ? "Incidentes de la organización" : "Mis tickets"));
        titulos.add(Estilos.subtitulo("Doble clic en una fila para ver el detalle, el diagnóstico y el historial"));
        cab.add(titulos, BorderLayout.NORTH);

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        filtros.setOpaque(false);
        cboEstado.addItem("Todos los estados");
        for (EstadoIncidente e : EstadoIncidente.values()) cboEstado.addItem(e);
        cboSeveridad.addItem("Todas las severidades");
        for (Severidad s : Severidad.values()) cboSeveridad.addItem(s);
        cboEstado.setRenderer(new javax.swing.DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;
            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> l, Object v, int i, boolean s, boolean f) {
                return super.getListCellRendererComponent(l, v instanceof EstadoIncidente e ? e.etiqueta() : v, i, s, f);
            }
        });
        cboSeveridad.setRenderer(new javax.swing.DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;
            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> l, Object v, int i, boolean s, boolean f) {
                return super.getListCellRendererComponent(l, v instanceof Severidad x ? x.etiqueta() : v, i, s, f);
            }
        });
        filtros.add(new JLabel("Estado:"));
        filtros.add(cboEstado);
        filtros.add(new JLabel("Severidad:"));
        filtros.add(cboSeveridad);
        filtros.add(new JLabel("Buscar:"));
        filtros.add(txtBuscar);
        JButton btnFiltrar = Estilos.secundario("Aplicar");
        btnFiltrar.addActionListener(e -> refrescar());
        txtBuscar.addActionListener(e -> refrescar());
        cboEstado.addActionListener(e -> refrescar());
        cboSeveridad.addActionListener(e -> refrescar());
        filtros.add(btnFiltrar);
        filtros.add(lblTotal);
        cab.add(filtros, BorderLayout.SOUTH);
        add(cab, BorderLayout.NORTH);

        Estilos.configurarTabla(tabla);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(220);
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) verDetalle();
            }
        });
        add(new JScrollPane(tabla), BorderLayout.CENTER);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        JButton btnDetalle = Estilos.secundario("Ver detalle");
        btnDetalle.addActionListener(e -> verDetalle());
        acciones.add(btnDetalle);
        if (personalTi) {
            JButton btnResolver = Estilos.primario("Resolver incidente escalado");
            btnResolver.addActionListener(e -> resolver());
            acciones.add(btnResolver);
        }
        add(acciones, BorderLayout.SOUTH);
    }

    private Incidente seleccionado() {
        int fila = tabla.getSelectedRow();
        return fila < 0 ? null : modelo.en(tabla.convertRowIndexToModel(fila));
    }

    private void verDetalle() {
        Incidente i = seleccionado();
        if (i == null) {
            JOptionPane.showMessageDialog(this, "Seleccione un incidente de la tabla");
            return;
        }
        new DialogoDetalle(SwingUtilities.getWindowAncestor(this), puertos, actor, i.codigo()).setVisible(true);
    }

    private void resolver() {
        Incidente i = seleccionado();
        if (i == null || i.estado() != EstadoIncidente.ESCALADO) {
            JOptionPane.showMessageDialog(this, "Seleccione un incidente en estado «Escalado»", "Resolver incidente",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JTextArea solucion = new JTextArea(5, 40);
        solucion.setLineWrap(true);
        solucion.setWrapStyleWord(true);
        Object[] contenido = {"<html><b>" + i.codigo() + "</b> · " + i.servicioAfectado() + "<br>Motivo del escalamiento: "
                + i.motivoEscalamiento() + "<br><br>Describa la solución aplicada (mínimo 10 caracteres):</html>",
                new JScrollPane(solucion)};
        if (JOptionPane.showConfirmDialog(this, contenido, "Resolver incidente escalado", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            Tareas.ejecutar(this, () -> puertos.atencion().resolverManualmente(actor, i.codigo(), solucion.getText()),
                    r -> {
                        JOptionPane.showMessageDialog(this, "Incidente " + r.codigo() + " resuelto");
                        refrescar();
                    });
        }
    }

    @Override
    public void refrescar() {
        Filtro f = new Filtro(cboEstado.getSelectedItem() instanceof EstadoIncidente e ? e : null,
                cboSeveridad.getSelectedItem() instanceof Severidad s ? s : null, txtBuscar.getText());
        Incidente sel = seleccionado();
        Tareas.refrescar(() -> puertos.consulta().listar(actor, f), lista -> {
            modelo.actualizar(lista);
            lblTotal.setText(lista.size() + " incidente(s)");
            if (sel != null) {
                int idx = modelo.indiceDe(sel.codigo());
                if (idx >= 0) {
                    int vista = tabla.convertRowIndexToView(idx);
                    tabla.setRowSelectionInterval(vista, vista);
                }
            }
        });
    }
}
