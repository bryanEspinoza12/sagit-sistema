package com.sagit.comun.fabrica;

import com.sagit.comun.puerto.entrada.ManejadorEventos;
import com.sagit.comun.puerto.salida.PublicadorEventos;
import com.sagit.modulo.auditoria.aplicacion.Auditor;
import com.sagit.modulo.ia.aplicacion.AgenteClasificacion;
import com.sagit.modulo.ia.aplicacion.AgenteDiagnostico;
import com.sagit.modulo.ia.aplicacion.AgenteEjecucionVerificacion;
import com.sagit.modulo.ia.puerto.salida.BaseConocimiento;
import com.sagit.modulo.ia.puerto.salida.MonitoreoMetricas;
import com.sagit.modulo.ia.puerto.salida.PlataformaEjecucion;
import com.sagit.modulo.incidentes.puerto.salida.IncidenteRepository;

import java.util.List;

/**
 * Patrón FACTORY para el módulo de inteligencia artificial: crea los tres agentes que atienden los eventos
 * del incidente (clasificación → diagnóstico → ejecución y verificación).
 */
public final class FabricaAgentes {

    private FabricaAgentes() {
    }

    public static List<ManejadorEventos> crear(IncidenteRepository incidentes, BaseConocimiento conocimiento,
                                               PublicadorEventos bus, Auditor auditor, double umbral,
                                               PlataformaEjecucion plataforma, MonitoreoMetricas monitoreo) {
        return List.of(
                new AgenteClasificacion(incidentes, bus, auditor),
                new AgenteDiagnostico(incidentes, conocimiento, bus, auditor, umbral),
                new AgenteEjecucionVerificacion(incidentes, plataforma, monitoreo, auditor));
    }
}
