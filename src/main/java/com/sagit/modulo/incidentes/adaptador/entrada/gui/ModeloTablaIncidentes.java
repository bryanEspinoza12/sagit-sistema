package com.sagit.modulo.incidentes.adaptador.entrada.gui;

import com.sagit.modulo.incidentes.dominio.Incidente;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;

/** Modelo de tabla de incidentes. Conserva la selección al refrescar. */
public class ModeloTablaIncidentes extends AbstractTableModel {

    private static final long serialVersionUID = 1L;
    private static final String[] COLUMNAS = {"Código", "Tipo", "Servicio afectado", "Estado", "Severidad",
            "Categoría", "Registrado por", "Fecha"};

    private transient List<Incidente> datos = new ArrayList<>();

    public void actualizar(List<Incidente> nuevos) {
        datos = new ArrayList<>(nuevos);
        fireTableDataChanged();
    }

    public Incidente en(int fila) {
        return fila < 0 || fila >= datos.size() ? null : datos.get(fila);
    }

    public int indiceDe(String codigo) {
        for (int i = 0; i < datos.size(); i++) {
            if (datos.get(i).codigo().equals(codigo)) return i;
        }
        return -1;
    }

    @Override
    public int getRowCount() {
        return datos.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNAS.length;
    }

    @Override
    public String getColumnName(int c) {
        return COLUMNAS[c];
    }

    @Override
    public Object getValueAt(int f, int c) {
        Incidente i = datos.get(f);
        return switch (c) {
            case 0 -> i.codigo();
            case 1 -> i.tipo().etiqueta();
            case 2 -> i.servicioAfectado();
            case 3 -> i.estado();
            case 4 -> i.severidad();
            case 5 -> i.categoria() == null ? "" : i.categoria();
            case 6 -> i.registradoPor();
            default -> i.fechaRegistro();
        };
    }
}
