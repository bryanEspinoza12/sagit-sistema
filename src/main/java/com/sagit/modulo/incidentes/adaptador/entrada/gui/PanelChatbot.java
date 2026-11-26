package com.sagit.modulo.incidentes.adaptador.entrada.gui;

import com.sagit.modulo.incidentes.puerto.entrada.ChatbotUseCase.Respuesta;

import com.sagit.comun.adaptador.entrada.gui.Estilos;
import com.sagit.comun.adaptador.entrada.gui.PuertosGui;
import com.sagit.comun.adaptador.entrada.gui.Tareas;
import com.sagit.modulo.usuarios.dominio.Actor;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javax.swing.JButton;
import javax.swing.JEditorPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/** RF08: chatbot de incidentes (responde en menos de 3 segundos). */
public class PanelChatbot extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final transient PuertosGui puertos;
    private final transient Actor actor;
    private final JEditorPane conversacion = new JEditorPane("text/html", "");
    private final StringBuilder html = new StringBuilder();
    private final JTextField txtMensaje = new JTextField();
    private final JButton btnEnviar = Estilos.primario("Enviar");

    public PanelChatbot(PuertosGui puertos, Actor actor) {
        super(new BorderLayout(0, 10));
        this.puertos = puertos;
        this.actor = actor;
        setBackground(Estilos.FONDO);
        Estilos.relleno(this, 18);

        JPanel cab = new JPanel(new GridLayout(2, 1));
        cab.setOpaque(false);
        cab.add(Estilos.titulo("Asistente virtual SA-GIT"));
        cab.add(Estilos.subtitulo("Consulte el estado de un ticket, vea sus tickets o reporte un problema conversando"));
        add(cab, BorderLayout.NORTH);

        conversacion.setEditable(false);
        add(new JScrollPane(conversacion), BorderLayout.CENTER);

        JPanel abajo = new JPanel(new BorderLayout(8, 6));
        abajo.setOpaque(false);
        JPanel rapidas = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        rapidas.setOpaque(false);
        for (String s : new String[]{"mis tickets", "INC-000001", "mi computadora está lenta", "ayuda"}) {
            JButton b = Estilos.secundario(s);
            b.addActionListener(e -> enviar(s));
            rapidas.add(b);
        }
        abajo.add(rapidas, BorderLayout.NORTH);
        abajo.add(txtMensaje, BorderLayout.CENTER);
        abajo.add(btnEnviar, BorderLayout.EAST);
        add(abajo, BorderLayout.SOUTH);

        btnEnviar.addActionListener(e -> enviar(txtMensaje.getText()));
        txtMensaje.addActionListener(e -> enviar(txtMensaje.getText()));
        agregar(false, "Hola " + actor.nombre() + ". Escriba «ayuda» para ver lo que puedo hacer.");
    }

    private void enviar(String mensaje) {
        if (mensaje == null || mensaje.isBlank()) return;
        agregar(true, mensaje);
        txtMensaje.setText("");
        btnEnviar.setEnabled(false);
        long inicio = System.nanoTime();
        Tareas.ejecutar(this, () -> puertos.chatbot().responder(actor, mensaje), (Respuesta r) -> {
            long ms = (System.nanoTime() - inicio) / 1_000_000;
            agregar(false, r.texto() + "\n(respondido en " + ms + " ms)");
            btnEnviar.setEnabled(true);
            txtMensaje.requestFocusInWindow();
        });
    }

    private void agregar(boolean usuario, String texto) {
        String t = texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
        String hora = LocalTime.now().format(HORA);
        if (usuario) {
            html.append("<table width='100%'><tr><td align='right'><table cellpadding='8' bgcolor='#1F4E79'><tr><td>"
                    + "<font color='white'>").append(t).append("</font></td></tr></table>")
                    .append("<font size='2' color='#8A94A3'>").append(hora).append("</font></td></tr></table>");
        } else {
            html.append("<table width='100%'><tr><td align='left'><table cellpadding='8' bgcolor='#E8EEF5'><tr><td>"
                    + "<b>SA-GIT:</b> ").append(t).append("</td></tr></table>")
                    .append("<font size='2' color='#8A94A3'>").append(hora).append("</font></td></tr></table>");
        }
        conversacion.setText("<html><body style='font-family:sans-serif;font-size:11px;margin:8px'>" + html + "</body></html>");
        SwingUtilities.invokeLater(() -> conversacion.setCaretPosition(conversacion.getDocument().getLength()));
    }
}
