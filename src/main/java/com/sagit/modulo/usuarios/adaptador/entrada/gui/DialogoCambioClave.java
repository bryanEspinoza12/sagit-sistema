package com.sagit.modulo.usuarios.adaptador.entrada.gui;

import com.sagit.comun.adaptador.entrada.gui.Estilos;
import com.sagit.comun.adaptador.entrada.gui.PuertosGui;
import com.sagit.comun.adaptador.entrada.gui.Tareas;
import com.sagit.modulo.usuarios.dominio.Actor;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;

/** Cambio de contraseña con la política de claves del dominio. */
public class DialogoCambioClave extends JDialog {

    private static final long serialVersionUID = 1L;

    public DialogoCambioClave(Window padre, PuertosGui puertos, Actor actor) {
        super(padre, "Cambiar contraseña", ModalityType.APPLICATION_MODAL);
        JPasswordField actual = new JPasswordField(18);
        JPasswordField nueva = new JPasswordField(18);
        JPasswordField repetir = new JPasswordField(18);
        JButton guardar = Estilos.primario("Guardar");
        JPanel p = Estilos.relleno(new JPanel(new GridBagLayout()), 18);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0; c.gridy = 0; p.add(Estilos.etiqueta("Contraseña actual"), c);
        c.gridx = 1; p.add(actual, c);
        c.gridx = 0; c.gridy = 1; p.add(Estilos.etiqueta("Nueva contraseña"), c);
        c.gridx = 1; p.add(nueva, c);
        c.gridx = 0; c.gridy = 2; p.add(Estilos.etiqueta("Repetir contraseña"), c);
        c.gridx = 1; p.add(repetir, c);
        c.gridx = 1; c.gridy = 3; p.add(Estilos.subtitulo("Mínimo 8 caracteres, mayúscula, minúscula y número"), c);
        c.gridx = 1; c.gridy = 4; c.anchor = GridBagConstraints.EAST; p.add(guardar, c);
        guardar.addActionListener(e -> {
            String n = new String(nueva.getPassword());
            if (!n.equals(new String(repetir.getPassword()))) {
                JOptionPane.showMessageDialog(this, "Las contraseñas nuevas no coinciden", "Revise los datos",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            String a = new String(actual.getPassword());
            Tareas.ejecutar(this, () -> {
                puertos.autenticacion().cambiarClave(actor, a, n);
                return true;
            }, ok -> {
                JOptionPane.showMessageDialog(this, "Contraseña actualizada", "Listo", JOptionPane.INFORMATION_MESSAGE);
                dispose();
            });
        });
        setContentPane(p);
        getRootPane().setDefaultButton(guardar);
        pack();
        setLocationRelativeTo(padre);
    }
}
