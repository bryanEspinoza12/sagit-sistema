package com.sagit.modulo.reportes.adaptador.entrada.gui;

import com.sagit.modulo.incidentes.puerto.entrada.ConsultaIncidentesUseCase.Filtro;

import com.sagit.comun.adaptador.entrada.gui.Estilos;
import com.sagit.comun.adaptador.entrada.gui.PuertosGui;
import com.sagit.comun.adaptador.entrada.gui.Tareas;
import com.sagit.comun.adaptador.entrada.gui.VentanaPrincipal;
import com.sagit.modulo.incidentes.dominio.EstadoIncidente;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.notificaciones.dominio.Notificacion;
import com.sagit.modulo.usuarios.dominio.Actor;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/** Panel de inicio: indicadores principales según el rol. */
public class PanelInicio extends JPanel implements VentanaPrincipal.Refrescable {

    private static final long serialVersionUID = 1L;

    private final transient PuertosGui puertos;
    private final transient Actor actor;
    private final JLabel[] valores = new JLabel[5];
    private final DefaultListModel<String> atencion = new DefaultListModel<>();
    private final DefaultListModel<String> avisos = new DefaultListModel<>();

    public PanelInicio(PuertosGui puertos, Actor actor, VentanaPrincipal ventana) {
        super(new BorderLayout(0, 14));
        this.puertos = puertos;
        this.actor = actor;
        setBackground(Estilos.FONDO);
        Estilos.relleno(this, 18);

        JPanel cabecera = new JPanel();
        cabecera.setOpaque(false);
        cabecera.setLayout(new BoxLayout(cabecera, BoxLayout.Y_AXIS));
        cabecera.add(Estilos.titulo("Hola, " + actor.nombre()));
        cabecera.add(Estilos.subtitulo(actor.rol().esPersonalTi()
                ? "Resumen del estado de los incidentes de la organización"
                : "Desde aquí puede reportar problemas y seguir el estado de sus tickets"));

        String[] nombres = actor.rol().esPersonalTi()
                ? new String[]{"Total de incidentes", "Pendientes de aprobación", "Escalados", "Resueltos", "MTTR (minutos)"}
                : new String[]{"Mis tickets", "En proceso", "Requieren atención", "Resueltos", "Último ticket"};
        JPanel tarjetas = new JPanel(new GridLayout(1, 5, 12, 0));
        tarjetas.setOpaque(false);
        for (int i = 0; i < 5; i++) {
            JPanel t = new JPanel(new BorderLayout());
            t.setBackground(Color.WHITE);
            t.setBorder(Estilos.tarjeta());
            JLabel n = Estilos.subtitulo(nombres[i]);
            valores[i] = new JLabel("—");
            valores[i].setFont(new Font("SansSerif", Font.BOLD, 26));
            valores[i].setForeground(i == 1 ? Estilos.ALERTA : i == 2 ? Estilos.PELIGRO : i == 3 ? Estilos.EXITO : Estilos.PRIMARIO);
            t.add(n, BorderLayout.NORTH);
            t.add(valores[i], BorderLayout.CENTER);
            tarjetas.add(t);
        }

        JPanel arriba = new JPanel(new BorderLayout(0, 14));
        arriba.setOpaque(false);
        arriba.add(cabecera, BorderLayout.NORTH);
        arriba.add(tarjetas, BorderLayout.CENTER);

        JPanel accesos = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        accesos.setOpaque(false);
        JButton reportar = Estilos.primario("Reportar un problema");
        reportar.addActionListener(e -> ventana.irA("Reportar problema"));
        JButton chat = Estilos.secundario("Abrir chatbot");
        chat.addActionListener(e -> ventana.irA("Chatbot"));
        accesos.add(reportar);
        accesos.add(chat);
        if (actor.rol().puedeAprobar()) {
            JButton apr = Estilos.secundario("Ir a aprobaciones");
            apr.addActionListener(e -> ventana.irA("Aprobaciones"));
            accesos.add(apr);
        }
        arriba.add(accesos, BorderLayout.SOUTH);

        JPanel listas = new JPanel(new GridLayout(1, 2, 12, 0));
        listas.setOpaque(false);
        listas.add(lista(actor.rol().esPersonalTi() ? "Requieren atención" : "Mis tickets recientes", atencion));
        listas.add(lista("Notificaciones recientes", avisos));

        add(arriba, BorderLayout.NORTH);
        add(listas, BorderLayout.CENTER);
    }

    private JPanel lista(String titulo, DefaultListModel<String> modelo) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(Color.WHITE);
        p.setBorder(Estilos.tarjeta());
        p.add(Estilos.etiqueta(titulo), BorderLayout.NORTH);
        JList<String> l = new JList<>(modelo);
        l.setFixedCellHeight(26);
        JScrollPane s = new JScrollPane(l);
        s.setBorder(BorderFactory.createEmptyBorder());
        p.add(s, BorderLayout.CENTER);
        return p;
    }

    @Override
    public void refrescar() {
        Tareas.refrescar(this::cargar, this::mostrar);
    }

    private record Datos(List<Incidente> incidentes, List<Notificacion> notificaciones, double mttr) {
    }

    private Datos cargar() {
        List<Incidente> lista = puertos.consulta().listar(actor, Filtro.TODOS);
        double mttr = actor.rol().esPersonalTi() ? puertos.consulta().metricas(actor).mttrMinutos() : 0;
        return new Datos(lista, puertos.consulta().notificaciones(actor, 15), mttr);
    }

    private void mostrar(Datos d) {
        List<Incidente> l = d.incidentes();
        long pendientes = l.stream().filter(i -> i.estado() == EstadoIncidente.PENDIENTE_APROBACION).count();
        long escalados = l.stream().filter(i -> i.estado() == EstadoIncidente.ESCALADO).count();
        long resueltos = l.stream().filter(i -> i.estado() == EstadoIncidente.RESUELTO).count();
        valores[0].setText(String.valueOf(l.size()));
        valores[3].setText(String.valueOf(resueltos));
        atencion.clear();
        if (actor.rol().esPersonalTi()) {
            valores[1].setText(String.valueOf(pendientes));
            valores[2].setText(String.valueOf(escalados));
            valores[4].setText(String.format(Locale.US, "%.1f", d.mttr()));
            l.stream().filter(i -> i.estado().requiereAtencion()).limit(20).forEach(i -> atencion.addElement(
                    i.codigo() + "  ·  " + i.estado().etiqueta() + "  ·  "
                            + (i.severidad() == null ? "" : i.severidad().etiqueta() + "  ·  ") + i.servicioAfectado()));
        } else {
            valores[1].setText(String.valueOf(l.stream().filter(i -> !i.estado().esFinal()).count()));
            valores[2].setText(String.valueOf(pendientes + escalados));
            valores[4].setText(l.isEmpty() ? "—" : l.get(0).codigo());
            valores[4].setFont(new Font("SansSerif", Font.BOLD, 20));
            l.stream().limit(20).forEach(i -> atencion.addElement(
                    i.codigo() + "  ·  " + i.estado().etiqueta() + "  ·  " + i.servicioAfectado()));
        }
        if (atencion.isEmpty()) atencion.addElement("No hay elementos por ahora");
        avisos.clear();
        d.notificaciones().forEach(n -> avisos.addElement(Estilos.fecha(n.fecha()) + "  ·  " + n.mensaje()));
        if (avisos.isEmpty()) avisos.addElement("Sin notificaciones");
    }
}
