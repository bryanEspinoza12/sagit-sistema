package com.sagit.modulo.incidentes.adaptador.entrada.gui;

import com.sagit.comun.adaptador.entrada.gui.Estilos;
import com.sagit.comun.adaptador.entrada.gui.PuertosGui;
import com.sagit.comun.adaptador.entrada.gui.Tareas;
import com.sagit.modulo.auditoria.dominio.EventoAuditoria;
import com.sagit.modulo.incidentes.dominio.DetalleComplejo;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.usuarios.dominio.Actor;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Window;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/** Detalle completo del incidente: datos, diagnóstico RAG, acción, decisión e historial de auditoría. */
public class DialogoDetalle extends JDialog {

    private static final long serialVersionUID = 1L;

    private final JEditorPane html = new JEditorPane("text/html", "");
    private final DefaultTableModel historial = new DefaultTableModel(new Object[]{"Fecha", "Usuario", "Acción", "Detalle"}, 0) {
        private static final long serialVersionUID = 1L;
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };

    public DialogoDetalle(Window padre, PuertosGui puertos, Actor actor, String codigo) {
        super(padre, "Detalle del incidente " + codigo, ModalityType.APPLICATION_MODAL);
        html.setEditable(false);
        JTable tabla = new JTable(historial);
        Estilos.configurarTabla(tabla);
        tabla.getColumnModel().getColumn(0).setPreferredWidth(120);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(420);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(html), new JScrollPane(tabla));
        split.setResizeWeight(0.65);
        JButton cerrar = Estilos.secundario("Cerrar");
        cerrar.addActionListener(e -> dispose());
        JPanel sur = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT));
        sur.add(cerrar);
        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(split, BorderLayout.CENTER);
        getContentPane().add(sur, BorderLayout.SOUTH);
        setPreferredSize(new Dimension(820, 660));
        pack();
        setLocationRelativeTo(padre);

        record Datos(Incidente i, List<EventoAuditoria> h) {
        }
        Tareas.ejecutar(this, () -> new Datos(puertos.consulta().buscar(actor, codigo),
                puertos.consulta().historial(actor, codigo)), d -> {
            html.setText(html(d.i()));
            html.setCaretPosition(0);
            d.h().forEach(e -> historial.addRow(new Object[]{Estilos.fecha(e.fecha()), e.usuario(), e.accion(), e.detalle()}));
        });
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String fila(String k, String v) {
        return "<tr><td style='color:#5B6675;width:190px'>" + k + "</td><td>" + v + "</td></tr>";
    }

    static String html(Incidente i) {
        String color = String.format("#%06X", Estilos.colorEstado(i.estado()).getRGB() & 0xFFFFFF);
        String sevColor = String.format("#%06X", Estilos.colorSeveridad(i.severidad()).getRGB() & 0xFFFFFF);
        StringBuilder sb = new StringBuilder("<html><body style='font-family:sans-serif;font-size:11px;margin:10px'>");
        sb.append("<h2 style='color:#1F4E79;margin:0'>").append(i.codigo()).append(" · ").append(esc(i.servicioAfectado())).append("</h2>");
        sb.append("<p><b style='color:").append(color).append("'>").append(i.estado().etiqueta()).append("</b>");
        if (i.severidad() != null) {
            sb.append(" &nbsp;|&nbsp; Severidad <b style='color:").append(sevColor).append("'>")
                    .append(i.severidad().etiqueta()).append("</b>");
        }
        sb.append(" &nbsp;|&nbsp; ").append(i.tipo().etiqueta()).append("</p>");

        sb.append("<h3>Reporte</h3><table>");
        sb.append(fila("Descripción", esc(i.descripcion())));
        if (!i.problemas().isEmpty()) sb.append(fila("Problemas marcados", esc(i.resumenProblemas())));
        sb.append(fila("Fuente", esc(i.fuente())));
        sb.append(fila("Registrado por", esc(i.registradoPor()) + " el " + Estilos.fecha(i.fechaRegistro())));
        sb.append(fila("Categoría", esc(i.categoria())));
        DetalleComplejo d = i.detalle();
        if (d != null) {
            sb.append(fila("Impacto", d.impacto().etiqueta() + " (" + d.usuariosAfectados() + " usuarios)"));
            sb.append(fila("Desde cuándo", esc(d.desdeCuando())));
            sb.append(fila("Servicio crítico", d.servicioCritico() ? "Sí" : "No"));
            sb.append(fila("Pasos intentados", esc(d.pasosIntentados())));
            sb.append(fila("¿Por qué es complejo?", esc(d.justificacion())));
        }
        sb.append("</table>");

        if (i.diagnostico() != null) {
            sb.append("<h3>Diagnóstico (base de conocimiento)</h3><table>");
            sb.append(fila("Causa raíz probable", esc(i.diagnostico().causaRaiz())));
            sb.append(fila("Confianza", i.diagnostico().confianzaPorcentaje() + " %"));
            sb.append(fila("Artículos de referencia", esc(String.join(" · ", i.diagnostico().articulos()))));
            sb.append("</table>");
        }
        if (i.accion() != null) {
            sb.append("<h3>Acción correctiva recomendada</h3><table>");
            sb.append(fila("Acción", esc(i.accion().descripcion())));
            sb.append(fila("Comando", "<code>" + esc(i.accion().comando()) + "</code>"));
            sb.append(fila("Riesgo", i.accion().riesgo().name()));
            sb.append(fila("Aprobación humana", i.accion().requiereAprobacion() ? "Requerida" : "No requerida"));
            sb.append("</table>");
        }
        if (i.decision() != null) {
            sb.append("<h3>Decisión del Administrador de TI</h3><table>");
            sb.append(fila("Decisión", i.decision().aprobada() ? "Aprobada" : "Rechazada"));
            sb.append(fila("Responsable", esc(i.decision().decididoPor()) + " el " + Estilos.fecha(i.decision().fecha())));
            sb.append(fila("Comentario / motivo", esc(i.decision().motivo())));
            sb.append("</table>");
        }
        if (i.resultadoEjecucion() != null || i.nivelEscalamiento() > 0 || i.solucionAplicada() != null) {
            sb.append("<h3>Resultado</h3><table>");
            if (i.resultadoEjecucion() != null) sb.append(fila("Ejecución", esc(i.resultadoEjecucion())));
            if (i.nivelEscalamiento() > 0) {
                sb.append(fila("Escalamiento", "Nivel " + i.nivelEscalamiento() + ": " + esc(i.motivoEscalamiento())));
            }
            if (i.solucionAplicada() != null) sb.append(fila("Solución aplicada", esc(i.solucionAplicada())));
            if (i.fechaResolucion() != null) sb.append(fila("Resuelto el", Estilos.fecha(i.fechaResolucion())));
            sb.append("</table>");
        }
        return sb.append("</body></html>").toString();
    }
}
