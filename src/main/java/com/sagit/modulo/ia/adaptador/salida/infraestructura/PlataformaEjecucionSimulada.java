package com.sagit.modulo.ia.adaptador.salida.infraestructura;

import com.sagit.modulo.ia.puerto.salida.PlataformaEjecucion.ResultadoEjecucion;

import com.sagit.modulo.ia.puerto.salida.PlataformaEjecucion;
import com.sagit.modulo.incidentes.dominio.AccionCorrectiva;
import com.sagit.modulo.incidentes.dominio.Incidente;


/** Adaptador simulado de la plataforma de ejecución (Ansible, scripts, Kubernetes...). */
public class PlataformaEjecucionSimulada implements PlataformaEjecucion {

    private final SimuladorInfraestructura sim;

    public PlataformaEjecucionSimulada(SimuladorInfraestructura sim) {
        this.sim = sim;
    }

    @Override
    public ResultadoEjecucion ejecutar(Incidente incidente, AccionCorrectiva accion) {
        sim.esperar();
        String cmd = accion.comando().isBlank() ? accion.descripcion() : accion.comando();
        if (sim.sorteo(sim.probabilidadEjecucion())) {
            return new ResultadoEjecucion(true, "Comando ejecutado en " + incidente.servicioAfectado() + ": " + cmd);
        }
        return new ResultadoEjecucion(false, "Tiempo de espera agotado al ejecutar: " + cmd);
    }
}
