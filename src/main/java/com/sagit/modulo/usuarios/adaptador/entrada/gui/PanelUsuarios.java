package com.sagit.modulo.usuarios.adaptador.entrada.gui;

import com.sagit.comun.adaptador.entrada.gui.Estilos;
import com.sagit.comun.adaptador.entrada.gui.PuertosGui;
import com.sagit.comun.adaptador.entrada.gui.Tareas;
import com.sagit.comun.adaptador.entrada.gui.VentanaPrincipal;
import com.sagit.modulo.usuarios.dominio.Actor;
import com.sagit.modulo.usuarios.dominio.Rol;
import com.sagit.modulo.usuarios.dominio.Usuario;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.List;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Gestión de cuentas (solo Administrador de TI). */
public class PanelUsuarios extends JPanel implements VentanaPrincipal.Refrescable {

    private static final long serialVersionUID = 1L;

    private final transient PuertosGui puertos;
    private final transient Actor actor;
    private final DefaultTableModel modelo = new DefaultTableModel(new Object[]{"Usuario", "Nombre", "Rol", "Estado", "Intentos fallidos"}, 0) {
        private static final long serialVersionUID = 1L;
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);
    private final JTextField txtUsuario = new JTextField(14);
    private final JTextField txtNombre = new JTextField(20);
    private final JComboBox<Rol> cboRol = new JComboBox<>(Rol.values());
    private final JPasswordField txtClave = new JPasswordField(14);

    public PanelUsuarios(PuertosGui puertos, Actor actor) {
        super(new BorderLayout(0, 10));
        this.puertos = puertos;
        this.actor = actor;
        setBackground(Estilos.FONDO);
        Estilos.relleno(this, 18);

        JPanel cab = new JPanel(new GridLayout(2, 1));
        cab.setOpaque(false);
        cab.add(Estilos.titulo("Usuarios del sistema"));
        cab.add(Estilos.subtitulo("Cree cuentas, asigne roles y active o desactive accesos. Las contraseñas se guardan cifradas (PBKDF2)."));
        add(cab, BorderLayout.NORTH);

        Estilos.configurarTabla(tabla);
        add(new JScrollPane(tabla), BorderLayout.CENTER);

        cboRol.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;
            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> l, Object v, int i, boolean s, boolean f) {
                return super.getListCellRendererComponent(l, v instanceof Rol r ? r.nombre() : v, i, s, f);
            }
        });
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(Estilos.tarjeta());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 4);
        c.anchor = GridBagConstraints.WEST;
        c.gridy = 0;
        c.gridx = 0; form.add(Estilos.etiqueta("Nuevo usuario"), c);
        c.gridy = 1;
        c.gridx = 0; form.add(new javax.swing.JLabel("Usuario"), c);
        c.gridx = 1; form.add(txtUsuario, c);
        c.gridx = 2; form.add(new javax.swing.JLabel("Nombre completo"), c);
        c.gridx = 3; form.add(txtNombre, c);
        c.gridy = 2;
        c.gridx = 0; form.add(new javax.swing.JLabel("Rol"), c);
        c.gridx = 1; form.add(cboRol, c);
        c.gridx = 2; form.add(new javax.swing.JLabel("Contraseña inicial"), c);
        c.gridx = 3; form.add(txtClave, c);
        JButton crear = Estilos.primario("Crear usuario");
        crear.addActionListener(e -> crear());
        c.gridx = 4; form.add(crear, c);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        JButton activar = Estilos.secundario("Activar / desbloquear");
        JButton desactivar = Estilos.peligro("Desactivar");
        activar.addActionListener(e -> cambiar(true));
        desactivar.addActionListener(e -> cambiar(false));
        acciones.add(activar);
        acciones.add(desactivar);

        JPanel sur = new JPanel(new BorderLayout(0, 8));
        sur.setOpaque(false);
        sur.add(acciones, BorderLayout.NORTH);
        sur.add(form, BorderLayout.CENTER);
        add(sur, BorderLayout.SOUTH);
    }

    private void crear() {
        String u = txtUsuario.getText();
        String n = txtNombre.getText();
        Rol r = (Rol) cboRol.getSelectedItem();
        String clave = new String(txtClave.getPassword());
        Tareas.ejecutar(this, () -> puertos.usuarios().crear(actor, u, n, r, clave), nuevo -> {
            JOptionPane.showMessageDialog(this, "Usuario " + nuevo.usuario() + " creado como " + nuevo.rol().nombre());
            txtUsuario.setText("");
            txtNombre.setText("");
            txtClave.setText("");
            refrescar();
        });
    }

    private void cambiar(boolean activo) {
        int f = tabla.getSelectedRow();
        if (f < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione un usuario");
            return;
        }
        String usuario = (String) modelo.getValueAt(tabla.convertRowIndexToModel(f), 0);
        Tareas.ejecutar(this, () -> {
            puertos.usuarios().cambiarEstado(actor, usuario, activo);
            return true;
        }, ok -> refrescar());
    }

    @Override
    public void refrescar() {
        Tareas.refrescar(() -> puertos.usuarios().listar(actor), (List<Usuario> lista) -> {
            int sel = tabla.getSelectedRow();
            modelo.setRowCount(0);
            for (Usuario u : lista) {
                modelo.addRow(new Object[]{u.usuario(), u.nombre(), u.rol().nombre(),
                        !u.activo() ? "Desactivado" : u.bloqueado() ? "Bloqueado" : "Activo", u.intentosFallidos()});
            }
            if (sel >= 0 && sel < modelo.getRowCount()) tabla.setRowSelectionInterval(sel, sel);
        });
    }
}
