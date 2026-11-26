package com.sagit.modulo.ia.adaptador.salida.infraestructura;

import com.sagit.modulo.ia.puerto.salida.MonitoreoMetricas.EstadoMetricas;

import com.sagit.modulo.ia.puerto.salida.MonitoreoMetricas;

import java.util.Locale;

/** Adaptador simulado de Prometheus: devuelve métricas de CPU y RAM del servicio. */
public class MonitoreoPrometheusSimulado implements MonitoreoMetricas {

    private final SimuladorInfraestructura sim;

    public MonitoreoPrometheusSimulado(SimuladorInfraestructura sim) {
        this.sim = sim;
    }

    @Override
    public EstadoMetricas consultar(String servicio) {
        sim.esperar();
        boolean normal = sim.sorteo(sim.probabilidadRecuperacion());
        double cpu = normal ? sim.entre(15, 45) : sim.entre(80, 99);
        double ram = normal ? sim.entre(25, 45) : sim.entre(85, 99);
        String detalle = String.format(Locale.US, "%s CPU %.0f%%, RAM %.0f%%", servicio, cpu, ram);
        return new EstadoMetricas(normal, cpu, ram, detalle);
    }
}
