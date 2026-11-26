package com.sagit.comun.dominio;


/**
 * Eventos que conectan a los agentes del SA-GIT (arquitectura orientada a eventos).
 * Se publican por el puerto PublicadorEventos; el adaptador decide si es en memoria o Kafka.
 */
public sealed interface EventoDominio
        permits EventoDominio.IncidenteRegistrado, EventoDominio.IncidenteClasificado, EventoDominio.AccionAutorizada {

    String idIncidente();

    /** RF01 terminado: el agente de clasificación debe actuar. */
    record IncidenteRegistrado(String idIncidente) implements EventoDominio {
    }

    /** RF02 terminado: el agente de diagnóstico debe actuar. */
    record IncidenteClasificado(String idIncidente) implements EventoDominio {
    }

    /** La acción no requiere aprobación o el administrador la aprobó: el agente de ejecución debe actuar. */
    record AccionAutorizada(String idIncidente) implements EventoDominio {
    }
}
