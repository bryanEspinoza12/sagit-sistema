package com.sagit.comun.adaptador.entrada.gui;

import com.sagit.modulo.incidentes.adaptador.entrada.gui.PanelAprobaciones;
import com.sagit.modulo.incidentes.adaptador.entrada.gui.PanelChatbot;
import com.sagit.modulo.incidentes.adaptador.entrada.gui.PanelIncidentes;
import com.sagit.modulo.incidentes.adaptador.entrada.gui.PanelReportar;
import com.sagit.modulo.notificaciones.dominio.Notificacion;
import com.sagit.modulo.reportes.adaptador.entrada.gui.PanelInicio;
import com.sagit.modulo.reportes.adaptador.entrada.gui.PanelReportes;
import com.sagit.modulo.usuarios.adaptador.entrada.gui.DialogoCambioClave;
import com.sagit.modulo.usuarios.adaptador.entrada.gui.LoginFrame;
import com.sagit.modulo.usuarios.adaptador.entrada.gui.PanelUsuarios;
import com.sagit.modulo.usuarios.dominio.Actor;
import com.sagit.modulo.usuarios.dominio.Rol;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.Timer;
import javax.swing.WindowConstants;

/** Ventana principal: las pestañas dependen del rol del usuario autenticado. */
public class VentanaPrincipal extends JFrame {

    private static final long serialVersionUID = 1L;

    /** Paneles que se refrescan periódicamente. */
    public interface Refrescable {
        void refrescar();
    }

    private final transient PuertosGui puertos;
    private final transient Actor actor;
    private final LoginFrame login;
    private final JTabbedPane pestanas = new JTabbedPane();
    private final transient List<Refrescable> refrescables = new ArrayList<>();
    private final JButton btnNotificaciones = Estilos.secundario("Notificaciones");
    private final Timer temporizador;

    public VentanaPrincipal(PuertosGui puertos, Actor actor, LoginFrame login) {
        super("SA-GIT | " + actor.nombre() + " (" + actor.rol().nombre() + ")");
        this.puertos = puertos;
        this.actor = actor;
        this.login = login;
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                cerrarSesion();
            }
        });

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(encabezado(), BorderLayout.NORTH);
        getContentPane().add(pestanas, BorderLayout.CENTER);
        construirPestanas();

        temporizador = new Timer(4000, e -> refrescarTodo());
        temporizador.start();
        refrescarTodo();
        setMinimumSize(new Dimension(1100, 720));
        setLocationRelativeTo(null);
    }

    private JPanel encabezado() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Estilos.PRIMARIO);
        p.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        JLabel marca = new JLabel("SA-GIT  ·  Gestión Inteligente de Incidentes TI");
        marca.setFont(new Font("SansSerif", Font.BOLD, 17));
        marca.setForeground(Color.WHITE);
        p.add(marca, BorderLayout.WEST);

        JPanel derecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        derecha.setOpaque(false);
        JLabel usuario = new JLabel(actor.nombre() + "  |  " + actor.rol().nombre());
        usuario.setForeground(new Color(0xDCE8F5));
        JButton btnClave = Estilos.secundario("Cambiar contraseña");
        JButton btnSalir = Estilos.secundario("Cerrar sesión");
        btnNotificaciones.addActionListener(e -> mostrarNotificaciones());
        btnClave.addActionListener(e -> new DialogoCambioClave(this, puertos, actor).setVisible(true));
        btnSalir.addActionListener(e -> cerrarSesion());
        derecha.add(usuario);
        derecha.add(btnNotificaciones);
        derecha.add(btnClave);
        derecha.add(btnSalir);
        p.add(derecha, BorderLayout.EAST);
        return p;
    }

    private void construirPestanas() {
        Rol rol = actor.rol();
        agregar("Inicio", new PanelInicio(puertos, actor, this));
        agregar("Reportar problema", new PanelReportar(puertos, actor, this));
        if (rol == Rol.USUARIO_FINAL) {
            agregar("Mis tickets", new PanelIncidentes(puertos, actor, false));
        } else {
            agregar("Incidentes", new PanelIncidentes(puertos, actor, true));
        }
        if (rol.puedeAprobar()) {
            agregar("Aprobaciones", new PanelAprobaciones(puertos, actor));
        }
        if (rol.esPersonalTi()) {
            agregar("Reportes y métricas", new PanelReportes(puertos, actor));
        }
        agregar("Chatbot", new PanelChatbot(puertos, actor));
        if (rol.puedeGestionarUsuarios()) {
            agregar("Usuarios", new PanelUsuarios(puertos, actor));
        }
    }

    private void agregar(String titulo, javax.swing.JComponent panel) {
        pestanas.addTab(titulo, panel);
        if (panel instanceof Refrescable r) {
            refrescables.add(r);
        }
    }

    public void irA(String titulo) {
        for (int i = 0; i < pestanas.getTabCount(); i++) {
            if (pestanas.getTitleAt(i).equals(titulo)) {
                pestanas.setSelectedIndex(i);
                return;
            }
        }
    }

    public void refrescarTodo() {
        refrescables.forEach(Refrescable::refrescar);
        Tareas.refrescar(() -> puertos.consulta().notificaciones(actor, 50), lista ->
                btnNotificaciones.setText("Notificaciones (" + lista.size() + ")"));
    }

    private void mostrarNotificaciones() {
        Tareas.ejecutar(this, () -> puertos.consulta().notificaciones(actor, 20), lista -> {
            if (lista.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No tiene notificaciones.", "Notificaciones", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            StringBuilder sb = new StringBuilder("<html><body style='width:420px'>");
            for (Notificacion n : lista) {
                sb.append("<p><b>").append(Estilos.fecha(n.fecha())).append("</b> — ").append(n.mensaje()).append("</p>");
            }
            JOptionPane.showMessageDialog(this, sb.append("</body></html>").toString(), "Notificaciones",
                    JOptionPane.INFORMATION_MESSAGE);
        });
    }

    private void cerrarSesion() {
        temporizador.stop();
        Tareas.ejecutar(this, () -> {
            puertos.autenticacion().cerrarSesion(actor);
            return true;
        }, ok -> {
            dispose();
            login.reaparecer();
        });
    }
}
