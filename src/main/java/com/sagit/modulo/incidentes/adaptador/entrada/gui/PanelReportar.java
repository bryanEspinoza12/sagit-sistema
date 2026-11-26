package com.sagit.modulo.incidentes.adaptador.entrada.gui;

import com.sagit.modulo.incidentes.puerto.entrada.RegistrarIncidenteUseCase.ComandoComplejo;
import com.sagit.modulo.incidentes.puerto.entrada.RegistrarIncidenteUseCase.ComandoComun;

import com.sagit.comun.adaptador.entrada.gui.Estilos;
import com.sagit.comun.adaptador.entrada.gui.PuertosGui;
import com.sagit.comun.adaptador.entrada.gui.Tareas;
import com.sagit.comun.adaptador.entrada.gui.VentanaPrincipal;
import com.sagit.modulo.incidentes.dominio.DetalleComplejo;
import com.sagit.modulo.incidentes.dominio.Impacto;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.incidentes.dominio.ProblemaComun;
import com.sagit.modulo.usuarios.dominio.Actor;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * RF01 desde el portal: dos formularios.
 * - Problema común: casillas para marcar (rápido, regla 1-2-3).
 * - Problema complejo: formulario detallado que exige explicar el porqué.
 */
public class PanelReportar extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient PuertosGui puertos;
    private final transient Actor actor;
    private final VentanaPrincipal ventana;

    // formulario común
    private final Map<ProblemaComun, JCheckBox> casillas = new EnumMap<>(ProblemaComun.class);
    private final JTextField txtServicioComun = new JTextField(30);
    private final JTextArea txtComentario = area(3);

    // formulario complejo
    private final JTextField txtServicio = new JTextField(30);
    private final JTextArea txtDescripcion = area(3);
    private final Map<Impacto, JRadioButton> impactos = new EnumMap<>(Impacto.class);
    private final JSpinner spnUsuarios = new JSpinner(new SpinnerNumberModel(1, 1, 100000, 1));
    private final JTextField txtDesde = new JTextField(30);
    private final JCheckBox chkCritico = new JCheckBox("Sí, es un servicio crítico para el negocio (ventas, pagos, producción...)");
    private final JTextArea txtPasos = area(2);
    private final JTextArea txtJustificacion = area(4);
    private final JLabel lblContador = Estilos.subtitulo("0 / " + DetalleComplejo.MIN_JUSTIFICACION + " caracteres mínimos");

    public PanelReportar(PuertosGui puertos, Actor actor, VentanaPrincipal ventana) {
        super(new BorderLayout(0, 10));
        this.puertos = puertos;
        this.actor = actor;
        this.ventana = ventana;
        setBackground(Estilos.FONDO);
        Estilos.relleno(this, 18);

        JPanel cab = new JPanel(new GridLayout(2, 1));
        cab.setOpaque(false);
        cab.add(Estilos.titulo("Reportar un problema"));
        cab.add(Estilos.subtitulo("Elija el formulario según el tipo de problema. Ambos se registran y procesan automáticamente."));
        add(cab, BorderLayout.NORTH);

        JTabbedPane tipos = new JTabbedPane();
        tipos.addTab("1. Problema común (rápido)", new JScrollPane(formularioComun()));
        tipos.addTab("2. Problema complejo (detallado)", new JScrollPane(formularioComplejo()));
        add(tipos, BorderLayout.CENTER);
    }

    private static JTextArea area(int filas) {
        JTextArea a = new JTextArea(filas, 30);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        return a;
    }

    // ------------------------------------------------------------------ problema común

    private JComponent formularioComun() {
        JPanel p = formulario();
        GridBagConstraints c = restricciones();
        p.add(Estilos.etiqueta("Paso 1. Marque los problemas que tiene (puede marcar varios)"), c);
        JPanel lista = new JPanel(new GridLayout(0, 2, 8, 4));
        lista.setOpaque(false);
        for (ProblemaComun pc : ProblemaComun.values()) {
            JCheckBox cb = new JCheckBox("<html>" + pc.descripcion() + " <font color='#5B6675'>(" + pc.categoria() + ")</font></html>");
            cb.setOpaque(false);
            casillas.put(pc, cb);
            lista.add(cb);
        }
        c.gridy++; p.add(lista, c);
        c.gridy++; c.insets = new Insets(16, 0, 4, 0);
        p.add(Estilos.etiqueta("Paso 2. Equipo o servicio afectado (opcional)"), c);
        c.gridy++; c.insets = new Insets(2, 0, 4, 0);
        txtServicioComun.setToolTipText("Por ejemplo: PC de recepción, Impresora del 2do piso, Correo institucional");
        p.add(txtServicioComun, c);
        c.gridy++; c.insets = new Insets(10, 0, 4, 0);
        p.add(Estilos.etiqueta("Comentario adicional (opcional)"), c);
        c.gridy++; c.insets = new Insets(2, 0, 4, 0);
        p.add(new JScrollPane(txtComentario), c);

        JButton enviar = Estilos.primario("Paso 3. Enviar reporte");
        JButton limpiar = Estilos.secundario("Limpiar");
        enviar.addActionListener(e -> enviarComun());
        limpiar.addActionListener(e -> limpiarComun());
        c.gridy++; c.insets = new Insets(16, 0, 0, 0);
        p.add(botones(limpiar, enviar), c);
        return envolver(p);
    }

    private void enviarComun() {
        List<ProblemaComun> marcados = new ArrayList<>();
        casillas.forEach((pc, cb) -> {
            if (cb.isSelected()) marcados.add(pc);
        });
        ComandoComun cmd = new ComandoComun(marcados, txtServicioComun.getText(), txtComentario.getText());
        Tareas.ejecutar(this, () -> puertos.registro().registrarComun(actor, cmd), i -> {
            confirmar(i);
            limpiarComun();
        });
    }

    private void limpiarComun() {
        casillas.values().forEach(cb -> cb.setSelected(false));
        txtServicioComun.setText("");
        txtComentario.setText("");
    }

    // ------------------------------------------------------------------ problema complejo

    private JComponent formularioComplejo() {
        JPanel p = formulario();
        GridBagConstraints c = restricciones();
        JLabel ayuda = new JLabel("<html>Use este formulario si el problema afecta a varias personas, a un servicio "
                + "importante o si ya intentó soluciones sin éxito. Los campos con * son obligatorios.</html>");
        ayuda.setForeground(Estilos.TEXTO_SUAVE);
        p.add(ayuda, c);
        c.gridy++; agregarCampo(p, c, "Servicio o sistema afectado *", txtServicio);
        c.gridy++; agregarCampo(p, c, "Describa el problema *", new JScrollPane(txtDescripcion));

        JPanel radios = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        radios.setOpaque(false);
        ButtonGroup grupo = new ButtonGroup();
        for (Impacto im : Impacto.values()) {
            JRadioButton rb = new JRadioButton(im.etiqueta());
            rb.setOpaque(false);
            grupo.add(rb);
            impactos.put(im, rb);
            radios.add(rb);
        }
        c.gridy++; agregarCampo(p, c, "¿A quiénes afecta? *", radios);
        JPanel envSpin = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        envSpin.setOpaque(false);
        spnUsuarios.setPreferredSize(new java.awt.Dimension(110, 26));
        envSpin.add(spnUsuarios);
        c.gridy++; agregarCampo(p, c, "Número aproximado de usuarios afectados *", envSpin);
        txtDesde.setToolTipText("Por ejemplo: desde hoy a las 8:00, desde ayer, hace una semana");
        c.gridy++; agregarCampo(p, c, "¿Desde cuándo ocurre? *", txtDesde);
        chkCritico.setOpaque(false);
        c.gridy++; agregarCampo(p, c, "¿Es un servicio crítico?", chkCritico);
        c.gridy++; agregarCampo(p, c, "¿Qué pasos ya intentó?", new JScrollPane(txtPasos));
        c.gridy++; agregarCampo(p, c, "¿Por qué considera que es un problema complejo? Explique el impacto *",
                new JScrollPane(txtJustificacion));
        c.gridy++; c.insets = new Insets(0, 0, 0, 0); p.add(lblContador, c);
        txtJustificacion.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { contar(); }
            public void removeUpdate(DocumentEvent e) { contar(); }
            public void changedUpdate(DocumentEvent e) { contar(); }
        });

        JButton enviar = Estilos.primario("Enviar reporte detallado");
        JButton limpiar = Estilos.secundario("Limpiar");
        enviar.addActionListener(e -> enviarComplejo());
        limpiar.addActionListener(e -> limpiarComplejo());
        c.gridy++; c.insets = new Insets(16, 0, 0, 0);
        p.add(botones(limpiar, enviar), c);
        return envolver(p);
    }

    private void contar() {
        int n = txtJustificacion.getText().strip().length();
        lblContador.setText(n + " / " + DetalleComplejo.MIN_JUSTIFICACION + " caracteres mínimos");
        lblContador.setForeground(n >= DetalleComplejo.MIN_JUSTIFICACION ? Estilos.EXITO : Estilos.TEXTO_SUAVE);
    }

    private void enviarComplejo() {
        Impacto impacto = impactos.entrySet().stream().filter(e -> e.getValue().isSelected())
                .map(Map.Entry::getKey).findFirst().orElse(null);
        String servicio = txtServicio.getText();
        String descripcion = txtDescripcion.getText();
        int usuarios = (Integer) spnUsuarios.getValue();
        String desde = txtDesde.getText();
        boolean critico = chkCritico.isSelected();
        String pasos = txtPasos.getText();
        String justificacion = txtJustificacion.getText();
        Tareas.ejecutar(this, () -> puertos.registro().registrarComplejo(actor, new ComandoComplejo(servicio, descripcion,
                new DetalleComplejo(impacto, desde, pasos, justificacion, critico, usuarios))), i -> {
            confirmar(i);
            limpiarComplejo();
        });
    }

    private void limpiarComplejo() {
        txtServicio.setText("");
        txtDescripcion.setText("");
        impactos.values().forEach(r -> r.setSelected(false));
        spnUsuarios.setValue(1);
        txtDesde.setText("");
        chkCritico.setSelected(false);
        txtPasos.setText("");
        txtJustificacion.setText("");
    }

    // ------------------------------------------------------------------ utilidades

    private void confirmar(Incidente i) {
        JOptionPane.showMessageDialog(this, "<html><b>Su incidente fue registrado con el código " + i.codigo()
                        + "</b><br><br>El sistema lo clasificará, diagnosticará y propondrá una solución automáticamente."
                        + "<br>Puede seguir su estado en «" + (actor.rol().esPersonalTi() ? "Incidentes" : "Mis tickets")
                        + "» o preguntando al chatbot.</html>",
                "Reporte enviado", JOptionPane.INFORMATION_MESSAGE);
        ventana.refrescarTodo();
    }

    private static JPanel formulario() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(Estilos.tarjeta());
        return p;
    }

    private static GridBagConstraints restricciones() {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 0, 4, 0);
        return c;
    }

    private static void agregarCampo(JPanel p, GridBagConstraints c, String etiqueta, JComponent campo) {
        c.insets = new Insets(10, 0, 2, 0);
        p.add(Estilos.etiqueta(etiqueta), c);
        c.gridy++;
        c.insets = new Insets(0, 0, 2, 0);
        p.add(campo, c);
    }

    private static JPanel botones(JButton... bs) {
        JPanel b = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        b.setOpaque(false);
        for (JButton x : bs) b.add(x);
        return b;
    }

    private static JComponent envolver(JPanel formulario) {
        JPanel w = new JPanel(new BorderLayout());
        w.setBackground(Estilos.FONDO);
        w.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        w.add(formulario, BorderLayout.NORTH);
        return w;
    }
}
