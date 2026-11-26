package com.sagit.modulo.usuarios.adaptador.entrada.gui;

import com.sagit.comun.adaptador.entrada.gui.Estilos;
import com.sagit.comun.adaptador.entrada.gui.PuertosGui;
import com.sagit.comun.adaptador.entrada.gui.VentanaPrincipal;
import com.sagit.modulo.usuarios.dominio.AccesoDenegadoException;
import com.sagit.modulo.usuarios.dominio.Actor;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;

/** Pantalla de inicio de sesión (RNF01). */
public class LoginFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final transient PuertosGui puertos;
    private final JTextField txtUsuario = new JTextField(18);
    private final JPasswordField txtClave = new JPasswordField(18);
    private final JButton btnIngresar = Estilos.primario("Iniciar sesión");
    private final JLabel lblMensaje = new JLabel(" ");

    public LoginFrame(PuertosGui puertos, boolean mostrarCuentasDemo) {
        super("SA-GIT | Iniciar sesión");
        this.puertos = puertos;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(panelMarca(), BorderLayout.WEST);
        getContentPane().add(panelFormulario(mostrarCuentasDemo), BorderLayout.CENTER);
        getRootPane().setDefaultButton(btnIngresar);
        btnIngresar.addActionListener(e -> ingresar());
        setMinimumSize(new Dimension(760, 430));
        pack();
        setLocationRelativeTo(null);
    }

    private JPanel panelMarca() {
        JPanel p = new JPanel();
        p.setBackground(Estilos.PRIMARIO);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(40, 34, 40, 34));
        p.setPreferredSize(new Dimension(320, 430));
        JLabel logo = new JLabel("SA-GIT");
        logo.setFont(new Font("SansSerif", Font.BOLD, 42));
        logo.setForeground(Color.WHITE);
        JLabel nombre = new JLabel("<html>Sistema Autónomo para la<br>Gestión Inteligente de<br>Incidentes TI</html>");
        nombre.setFont(new Font("SansSerif", Font.PLAIN, 16));
        nombre.setForeground(new Color(0xDCE8F5));
        JLabel pie = new JLabel("<html>Detección · Clasificación · Diagnóstico<br>Aprobación · Verificación</html>");
        pie.setFont(new Font("SansSerif", Font.PLAIN, 12));
        pie.setForeground(new Color(0xA9C4E0));
        p.add(logo);
        p.add(Box.createVerticalStrut(12));
        p.add(nombre);
        p.add(Box.createVerticalGlue());
        p.add(pie);
        return p;
    }

    private JPanel panelFormulario(boolean demo) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 0, 4, 0);
        c.gridy = 0; p.add(Estilos.titulo("Bienvenido"), c);
        c.gridy = 1; p.add(Estilos.subtitulo("Ingrese con su cuenta institucional"), c);
        c.gridy = 2; c.insets = new Insets(18, 0, 4, 0); p.add(Estilos.etiqueta("Usuario"), c);
        c.gridy = 3; c.insets = new Insets(0, 0, 4, 0); p.add(txtUsuario, c);
        c.gridy = 4; c.insets = new Insets(10, 0, 4, 0); p.add(Estilos.etiqueta("Contraseña"), c);
        c.gridy = 5; c.insets = new Insets(0, 0, 4, 0); p.add(txtClave, c);
        lblMensaje.setForeground(Estilos.PELIGRO);
        c.gridy = 6; c.insets = new Insets(8, 0, 4, 0); p.add(lblMensaje, c);
        c.gridy = 7; c.insets = new Insets(8, 0, 4, 0); p.add(btnIngresar, c);
        if (demo) {
            JLabel cuentas = new JLabel("<html><b>Cuentas de prueba</b><br>admin / Admin123*<br>"
                    + "soporte / Soporte123*<br>usuario / Usuario123*</html>");
            cuentas.setFont(new Font("SansSerif", Font.PLAIN, 11));
            cuentas.setForeground(Estilos.TEXTO_SUAVE);
            c.gridy = 8; c.insets = new Insets(18, 0, 0, 0); p.add(cuentas, c);
        }
        return p;
    }

    private void ingresar() {
        String usuario = txtUsuario.getText();
        String clave = new String(txtClave.getPassword());
        if (usuario.isBlank() || clave.isBlank()) {
            lblMensaje.setText("Ingrese usuario y contraseña");
            return;
        }
        btnIngresar.setEnabled(false);
        lblMensaje.setForeground(Estilos.TEXTO_SUAVE);
        lblMensaje.setText("Verificando...");
        new SwingWorker<Actor, Void>() {
            @Override
            protected Actor doInBackground() {
                Actor a = puertos.autenticacion().iniciarSesion(usuario, clave);
                if (!a.rol().usaInterfaz()) {
                    throw new AccesoDenegadoException("La cuenta de monitoreo solo puede usar la API");
                }
                return a;
            }

            @Override
            protected void done() {
                btnIngresar.setEnabled(true);
                try {
                    Actor actor = get();
                    txtClave.setText("");
                    new VentanaPrincipal(puertos, actor, LoginFrame.this).setVisible(true);
                    setVisible(false);
                } catch (ExecutionException e) {
                    lblMensaje.setForeground(Estilos.PELIGRO);
                    lblMensaje.setText("<html>" + e.getCause().getMessage() + "</html>");
                    txtClave.setText("");
                    txtClave.requestFocusInWindow();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    /** Vuelve a mostrar el login al cerrar sesión. */
    public void reaparecer() {
        lblMensaje.setForeground(Estilos.TEXTO_SUAVE);
        lblMensaje.setText("Sesión cerrada");
        txtUsuario.setText("");
        setVisible(true);
        txtUsuario.requestFocusInWindow();
    }
}
