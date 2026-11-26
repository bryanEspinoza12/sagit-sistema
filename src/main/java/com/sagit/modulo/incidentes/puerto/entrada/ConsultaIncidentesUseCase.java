package com.sagit.modulo.incidentes.puerto.entrada;

import com.sagit.modulo.usuarios.dominio.Usuario;
import com.sagit.modulo.reportes.dominio.CalculadoraMetricas.ResumenMetricas;

import com.sagit.modulo.auditoria.dominio.EventoAuditoria;
import com.sagit.modulo.incidentes.dominio.EstadoIncidente;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.incidentes.dominio.Severidad;
import com.sagit.modulo.notificaciones.dominio.Notificacion;
import com.sagit.modulo.usuarios.dominio.Actor;

import java.util.List;

/** RF07: estado, historial, métricas y reportes de los incidentes. */
public interface ConsultaIncidentesUseCase {

    record Filtro(EstadoIncidente estado, Severidad severidad, String texto) {
        public static final Filtro TODOS = new Filtro(null, null, null);
    }

    Incidente buscar(Actor actor, String codigo);

    /** Personal de TI: todos los incidentes. Usuario final: solo los suyos. */
    List<Incidente> listar(Actor actor, Filtro filtro);

    List<EventoAuditoria> historial(Actor actor, String codigo);

    List<EventoAuditoria> auditoriaReciente(Actor actor, int limite);

    ResumenMetricas metricas(Actor actor);

    List<Notificacion> notificaciones(Actor actor, int limite);
}
