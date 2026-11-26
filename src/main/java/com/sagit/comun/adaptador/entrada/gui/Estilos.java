package com.sagit.comun.adaptador.entrada.gui;

import com.sagit.modulo.incidentes.dominio.EstadoIncidente;
import com.sagit.modulo.incidentes.dominio.Severidad;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Insets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;

/** Colores, fuentes y componentes con la identidad visual del SA-GIT. */
public final class Estilos {

    public static final Color PRIMARIO = new Color(0x1F4E79);
    public static final Color PRIMARIO_OSCURO = new Color(0x163A5C);
    public static final Color FONDO = new Color(0xF3F5F8);
    public static final Color BLANCO = Color.WHITE;
    public static final Color BORDE = new Color(0xD5DBE3);
    public static final Color TEXTO_SUAVE = new Color(0x5B6675);
    public static final Color EXITO = new Color(0x2E7D32);
    public static final Color ALERTA = new Color(0xB26A00);
    public static final Color PELIGRO = new Color(0xC62828);
    public static final Color NARANJA = new Color(0xD84315);

    public static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Estilos() {
    }

    public static void instalar() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignorada) {
            // se usa el aspecto por defecto
        }
        UIManager.put("control", FONDO);
        UIManager.put("nimbusBase", PRIMARIO);
        UIManager.put("nimbusFocus", new Color(0x6FA8DC));
        UIManager.put("nimbusSelectionBackground", PRIMARIO);
        Font base = new Font("SansSerif", Font.PLAIN, 13);
        for (String k : new String[]{"Label.font", "Button.font", "TextField.font", "TextArea.font", "Table.font",
                "ComboBox.font", "CheckBox.font", "RadioButton.font", "TabbedPane.font", "PasswordField.font",
                "List.font", "Spinner.font", "TableHeader.font"}) {
            UIManager.put(k, base);
        }
    }

    public static JLabel titulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(new Font("SansSerif", Font.BOLD, 18));
        l.setForeground(PRIMARIO_OSCURO);
        return l;
    }

    public static JLabel subtitulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(new Font("SansSerif", Font.PLAIN, 13));
        l.setForeground(TEXTO_SUAVE);
        return l;
    }

    public static JLabel etiqueta(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(new Font("SansSerif", Font.BOLD, 13));
        return l;
    }

    public static JButton primario(String texto) {
        JButton b = new JButton(texto);
        b.setBackground(PRIMARIO);
        b.setForeground(Color.WHITE);
        b.setFont(new Font("SansSerif", Font.BOLD, 13));
        b.setMargin(new Insets(6, 16, 6, 16));
        return b;
    }

    public static JButton secundario(String texto) {
        JButton b = new JButton(texto);
        b.setMargin(new Insets(5, 12, 5, 12));
        return b;
    }

    public static JButton peligro(String texto) {
        JButton b = primario(texto);
        b.setBackground(PELIGRO);
        return b;
    }

    public static Border tarjeta() {
        return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDE),
                BorderFactory.createEmptyBorder(14, 16, 14, 16));
    }

    public static <T extends JComponent> T relleno(T c, int px) {
        c.setBorder(BorderFactory.createEmptyBorder(px, px, px, px));
        return c;
    }

    public static Color colorSeveridad(Severidad s) {
        if (s == null) return TEXTO_SUAVE;
        return switch (s) {
            case BAJA -> EXITO;
            case MEDIA -> ALERTA;
            case ALTA -> NARANJA;
            case CRITICA -> PELIGRO;
        };
    }

    public static Color colorEstado(EstadoIncidente e) {
        return switch (e) {
            case RESUELTO -> EXITO;
            case PENDIENTE_APROBACION -> ALERTA;
            case ESCALADO, RECHAZADO -> PELIGRO;
            default -> PRIMARIO;
        };
    }

    public static String fecha(LocalDateTime f) {
        return f == null ? "" : f.format(FECHA);
    }

    /** Renderer que colorea severidad y estado en las tablas. */
    public static class RendererColores extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int fila, int col) {
            Component c = super.getTableCellRendererComponent(t, v, sel, foco, fila, col);
            setFont(getFont().deriveFont(Font.PLAIN));
            if (!sel) {
                c.setForeground(Color.DARK_GRAY);
                c.setBackground(fila % 2 == 0 ? Color.WHITE : new Color(0xF7F9FC));
            }
            if (v instanceof Severidad s) {
                setText(s.etiqueta());
                if (!sel) setForeground(colorSeveridad(s));
                setFont(getFont().deriveFont(Font.BOLD));
            } else if (v instanceof EstadoIncidente e) {
                setText(e.etiqueta());
                if (!sel) setForeground(colorEstado(e));
                setFont(getFont().deriveFont(Font.BOLD));
            } else if (v instanceof LocalDateTime f) {
                setText(fecha(f));
            }
            return c;
        }
    }

    public static void configurarTabla(JTable tabla) {
        tabla.setRowHeight(26);
        tabla.setAutoCreateRowSorter(true);
        tabla.setFillsViewportHeight(true);
        tabla.setShowVerticalLines(false);
        tabla.setGridColor(BORDE);
        tabla.setDefaultRenderer(Object.class, new RendererColores());
        tabla.getTableHeader().setReorderingAllowed(false);
    }
}
