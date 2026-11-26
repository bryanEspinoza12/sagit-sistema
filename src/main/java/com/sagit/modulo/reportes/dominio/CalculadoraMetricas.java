package com.sagit.modulo.reportes.dominio;

import com.sagit.modulo.incidentes.dominio.EstadoIncidente;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.incidentes.dominio.Severidad;

import java.time.Duration;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.TreeMap;

/** Métricas de desempeño (RF07): MTTR, totales por estado, severidad y categoría. */
public class CalculadoraMetricas {

    public record ResumenMetricas(int total, int resueltos, int pendientesAprobacion, int escalados,
                                  double mttrMinutos, double porcentajeResolucionAutomatica,
                                  Map<EstadoIncidente, Integer> porEstado, Map<Severidad, Integer> porSeveridad,
                                  Map<String, Integer> porCategoria) {
    }

    public ResumenMetricas calcular(Collection<Incidente> incidentes) {
        Map<EstadoIncidente, Integer> porEstado = new EnumMap<>(EstadoIncidente.class);
        Map<Severidad, Integer> porSeveridad = new EnumMap<>(Severidad.class);
        Map<String, Integer> porCategoria = new TreeMap<>();
        for (EstadoIncidente e : EstadoIncidente.values()) porEstado.put(e, 0);
        for (Severidad s : Severidad.values()) porSeveridad.put(s, 0);

        long sumaMinutos = 0;
        int resueltos = 0;
        int automaticos = 0;
        for (Incidente i : incidentes) {
            porEstado.merge(i.estado(), 1, Integer::sum);
            if (i.severidad() != null) porSeveridad.merge(i.severidad(), 1, Integer::sum);
            if (i.categoria() != null) porCategoria.merge(i.categoria(), 1, Integer::sum);
            Duration d = i.tiempoResolucion();
            if (i.estado() == EstadoIncidente.RESUELTO && d != null) {
                resueltos++;
                sumaMinutos += d.toSeconds();
                if (i.nivelEscalamiento() == 0) automaticos++;
            }
        }
        double mttr = resueltos == 0 ? 0 : (sumaMinutos / 60.0) / resueltos;
        double pctAuto = resueltos == 0 ? 0 : automaticos * 100.0 / resueltos;
        return new ResumenMetricas(incidentes.size(), resueltos,
                porEstado.get(EstadoIncidente.PENDIENTE_APROBACION), porEstado.get(EstadoIncidente.ESCALADO),
                mttr, pctAuto, porEstado, porSeveridad, porCategoria);
    }
}
