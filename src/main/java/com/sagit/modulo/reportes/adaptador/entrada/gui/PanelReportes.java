package com.sagit.modulo.reportes.adaptador.entrada.gui;

import com.sagit.modulo.reportes.dominio.CalculadoraMetricas.ResumenMetricas;
import com.sagit.modulo.incidentes.puerto.entrada.ConsultaIncidentesUseCase.Filtro;

import com.sagit.comun.adaptador.entrada.gui.Estilos;
import com.sagit.comun.adaptador.entrada.gui.PuertosGui;
import com.sagit.comun.adaptador.entrada.gui.Tareas;
import com.sagit.comun.adaptador.entrada.gui.VentanaPrincipal;
import com.sagit.modulo.auditoria.dominio.EventoAuditoria;
import com.sagit.modulo.incidentes.dominio.EstadoIncidente;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.incidentes.dominio.Severidad;
import com.sagit.modulo.usuarios.dominio.Actor;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/** RF07: métricas (MTTR), distribución por estado y severidad, auditoría y exportación a CSV. */
public class PanelReportes extends JPanel implements VentanaPrincipal.Refrescable {

    private static final long serialVersionUID = 1L;

    private final transient PuertosGui puertos;
    private final transient Actor actor;
    private final JLabel lblResumen = new JLabel(" ");
    private final Barras barrasEstado = new Barras("Incidentes por estado");
    private final Barras barrasSeveridad = new Barras("Incidentes por severidad");
    private final DefaultTableModel auditoria = new DefaultTableModel(new Object[]{"Fecha", "Usuario", "Acción", "Incidente", "Detalle"}, 0) {
        private static final long serialVersionUID = 1L;
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };

    public PanelReportes(PuertosGui puertos, Actor actor) {
        super(new BorderLayout(0, 12));
        this.puertos = puertos;
        this.actor = actor;
        setBackground(Estilos.FONDO);
        Estilos.relleno(this, 18);

        JPanel cab = new JPanel(new BorderLayout());
        cab.setOpaque(false);
        JPanel t = new JPanel(new GridLayout(3, 1));
        t.setOpaque(false);
        t.add(Estilos.titulo("Reportes y métricas"));
        t.add(Estilos.subtitulo("Desempeño de la atención de incidentes y trazabilidad de las acciones (auditoría)"));
        lblResumen.setFont(new Font("SansSerif", Font.BOLD, 13));
        t.add(lblResumen);
        cab.add(t, BorderLayout.CENTER);
        JPanel b = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        b.setOpaque(false);
        JButton exportar = Estilos.primario("Exportar incidentes a CSV");
        exportar.addActionListener(e -> exportar());
        b.add(exportar);
        cab.add(b, BorderLayout.EAST);
        add(cab, BorderLayout.NORTH);

        JPanel graficos = new JPanel(new GridLayout(1, 2, 12, 0));
        graficos.setOpaque(false);
        graficos.add(barrasEstado);
        graficos.add(barrasSeveridad);
        graficos.setPreferredSize(new Dimension(100, 260));

        JTable tabla = new JTable(auditoria);
        Estilos.configurarTabla(tabla);
        tabla.getColumnModel().getColumn(4).setPreferredWidth(420);
        JPanel aud = new JPanel(new BorderLayout(0, 6));
        aud.setOpaque(false);
        aud.add(Estilos.etiqueta("Auditoría reciente (RNF05)"), BorderLayout.NORTH);
        aud.add(new JScrollPane(tabla), BorderLayout.CENTER);

        JPanel centro = new JPanel(new BorderLayout(0, 12));
        centro.setOpaque(false);
        centro.add(graficos, BorderLayout.NORTH);
        centro.add(aud, BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);
    }

    private record Datos(ResumenMetricas m, List<EventoAuditoria> aud) {
    }

    @Override
    public void refrescar() {
        Tareas.refrescar(() -> new Datos(puertos.consulta().metricas(actor),
                puertos.consulta().auditoriaReciente(actor, 200)), d -> {
            ResumenMetricas m = d.m();
            lblResumen.setText(String.format(Locale.US,
                    "Total: %d   ·   Resueltos: %d   ·   Pendientes de aprobación: %d   ·   Escalados: %d   ·   MTTR: %.2f min   ·   Resolución automática: %.0f %%",
                    m.total(), m.resueltos(), m.pendientesAprobacion(), m.escalados(), m.mttrMinutos(),
                    m.porcentajeResolucionAutomatica()));
            Map<String, Integer> est = new LinkedHashMap<>();
            Map<String, Color> colEst = new LinkedHashMap<>();
            for (EstadoIncidente e : EstadoIncidente.values()) {
                if (m.porEstado().get(e) > 0) {
                    est.put(e.etiqueta(), m.porEstado().get(e));
                    colEst.put(e.etiqueta(), Estilos.colorEstado(e));
                }
            }
            barrasEstado.datos(est, colEst);
            Map<String, Integer> sev = new LinkedHashMap<>();
            Map<String, Color> colSev = new LinkedHashMap<>();
            for (Severidad s : Severidad.values()) {
                sev.put(s.etiqueta(), m.porSeveridad().get(s));
                colSev.put(s.etiqueta(), Estilos.colorSeveridad(s));
            }
            barrasSeveridad.datos(sev, colSev);
            auditoria.setRowCount(0);
            d.aud().forEach(e -> auditoria.addRow(new Object[]{Estilos.fecha(e.fecha()), e.usuario(), e.accion(),
                    e.codigoIncidente(), e.detalle()}));
        });
    }

    private void exportar() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new java.io.File("incidentes-sagit.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path destino = fc.getSelectedFile().toPath();
        Tareas.ejecutar(this, () -> {
            List<Incidente> lista = puertos.consulta().listar(actor, Filtro.TODOS);
            try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(destino, StandardCharsets.UTF_8))) {
                w.print('﻿'); // BOM para que Excel reconozca UTF-8
                w.println("Codigo;Tipo;Servicio;Estado;Severidad;Categoria;Registrado por;Fecha registro;Fecha resolucion;Minutos de resolucion");
                for (Incidente i : lista) {
                    List<String> c = new ArrayList<>(List.of(i.codigo(), i.tipo().etiqueta(), i.servicioAfectado(),
                            i.estado().etiqueta(), i.severidad() == null ? "" : i.severidad().etiqueta(),
                            i.categoria() == null ? "" : i.categoria(), i.registradoPor(), Estilos.fecha(i.fechaRegistro()),
                            Estilos.fecha(i.fechaResolucion()),
                            i.tiempoResolucion() == null ? "" : String.format(Locale.US, "%.2f", i.tiempoResolucion().toSeconds() / 60.0)));
                    w.println(String.join(";", c.stream().map(x -> "\"" + x.replace("\"", "\"\"") + "\"").toList()));
                }
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo guardar el archivo: " + e.getMessage(), e);
            }
            return lista.size();
        }, n -> JOptionPane.showMessageDialog(this, n + " incidentes exportados a " + destino, "Exportación completa",
                JOptionPane.INFORMATION_MESSAGE));
    }

    /** Gráfico de barras horizontal simple dibujado con Java2D. */
    static class Barras extends JPanel {
        private static final long serialVersionUID = 1L;
        private final String titulo;
        private transient Map<String, Integer> valores = Map.of();
        private transient Map<String, Color> colores = Map.of();

        Barras(String titulo) {
            this.titulo = titulo;
            setBackground(Color.WHITE);
            setBorder(Estilos.tarjeta());
        }

        void datos(Map<String, Integer> v, Map<String, Color> c) {
            valores = v;
            colores = c;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Estilos.PRIMARIO_OSCURO);
            g.setFont(new Font("SansSerif", Font.BOLD, 13));
            g.drawString(titulo, 16, 26);
            if (valores.isEmpty()) {
                g.setColor(Estilos.TEXTO_SUAVE);
                g.drawString("Sin datos", 16, 56);
                return;
            }
            int max = Math.max(1, valores.values().stream().mapToInt(Integer::intValue).max().orElse(1));
            int x0 = 185;
            int ancho = getWidth() - x0 - 50;
            int y = 44;
            int alto = Math.max(14, Math.min(24, (getHeight() - 60) / Math.max(1, valores.size()) - 6));
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            for (Map.Entry<String, Integer> e : valores.entrySet()) {
                g.setColor(Color.DARK_GRAY);
                g.drawString(e.getKey(), 16, y + alto - 5);
                int w = (int) Math.round(ancho * (e.getValue() / (double) max));
                g.setColor(colores.getOrDefault(e.getKey(), Estilos.PRIMARIO));
                g.fillRoundRect(x0, y, Math.max(2, w), alto, 4, 4);
                g.setColor(Color.DARK_GRAY);
                g.drawString(String.valueOf(e.getValue()), x0 + Math.max(2, w) + 6, y + alto - 5);
                y += alto + 6;
            }
        }
    }
}
