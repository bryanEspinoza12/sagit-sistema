package com.sagit.modulo.ia.aplicacion;

import com.sagit.modulo.incidentes.dominio.MotorClasificacion.Clasificacion;

import com.sagit.comun.dominio.EventoDominio;
import com.sagit.comun.puerto.entrada.ManejadorEventos;
import com.sagit.comun.puerto.salida.PublicadorEventos;
import com.sagit.modulo.auditoria.aplicacion.Auditor;
import com.sagit.modulo.incidentes.dominio.EstadoIncidente;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.incidentes.dominio.MotorClasificacion;
import com.sagit.modulo.incidentes.dominio.Severidad;
import com.sagit.modulo.incidentes.puerto.salida.IncidenteRepository;
import com.sagit.modulo.usuarios.dominio.Actor;
import com.sagit.modulo.usuarios.dominio.Rol;


/** Agente de detección y clasificación (RF02): reacciona a IncidenteRegistrado. */
public class AgenteClasificacion implements ManejadorEventos {

    private final IncidenteRepository repositorio;
    private final PublicadorEventos eventos;
    private final Auditor auditor;
    private final MotorClasificacion motor = new MotorClasificacion();

    public AgenteClasificacion(IncidenteRepository repositorio, PublicadorEventos eventos, Auditor auditor) {
        this.repositorio = repositorio;
        this.eventos = eventos;
        this.auditor = auditor;
    }

    @Override
    public boolean atiende(EventoDominio evento) {
        return evento instanceof EventoDominio.IncidenteRegistrado;
    }

    @Override
    public void manejar(EventoDominio evento) {
        Incidente i = repositorio.buscarPorId(evento.idIncidente()).orElse(null);
        if (i == null || i.estado() != EstadoIncidente.REGISTRADO) {
            return;
        }
        Clasificacion c = motor.clasificar(i);
        i.clasificar(c.severidad(), c.categoria(), auditor.ahora());
        repositorio.guardar(i);
        auditor.registrar(Actor.SISTEMA, "CLASIFICACION", i.codigo(),
                "Severidad " + c.severidad().etiqueta() + ", categoría " + c.categoria());
        if (c.severidad() == Severidad.CRITICA) {
            auditor.notificarRol(Rol.ADMINISTRADOR_TI, i.codigo(),
                    "Incidente CRÍTICO " + i.codigo() + " en " + i.servicioAfectado());
            auditor.notificarRol(Rol.SOPORTE_TI, i.codigo(),
                    "Incidente CRÍTICO " + i.codigo() + " en " + i.servicioAfectado());
        }
        eventos.publicar(new EventoDominio.IncidenteClasificado(i.id()));
    }
}
