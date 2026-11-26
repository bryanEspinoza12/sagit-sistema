package com.sagit.modulo.incidentes.aplicacion;

import com.sagit.comun.dominio.EventoDominio;
import com.sagit.comun.dominio.RecursoNoEncontradoException;
import com.sagit.comun.puerto.salida.PublicadorEventos;
import com.sagit.modulo.auditoria.aplicacion.Auditor;
import com.sagit.modulo.incidentes.dominio.Decision;
import com.sagit.modulo.incidentes.dominio.EstadoIncidente;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.incidentes.puerto.entrada.AprobacionUseCase;
import com.sagit.modulo.incidentes.puerto.salida.IncidenteRepository;
import com.sagit.modulo.usuarios.dominio.Actor;
import com.sagit.modulo.usuarios.dominio.Rol;

import java.util.Comparator;
import java.util.List;

/** RF05 / RNF06: aprobación humana de acciones críticas. El rechazo escala al nivel 2. */
public class AprobacionService implements AprobacionUseCase {

    private final IncidenteRepository repositorio;
    private final PublicadorEventos eventos;
    private final Auditor auditor;

    public AprobacionService(IncidenteRepository repositorio, PublicadorEventos eventos, Auditor auditor) {
        this.repositorio = repositorio;
        this.eventos = eventos;
        this.auditor = auditor;
    }

    @Override
    public List<Incidente> pendientes(Actor actor) {
        actor.exigirAprobador();
        return repositorio.listar().stream()
                .filter(i -> i.estado() == EstadoIncidente.PENDIENTE_APROBACION)
                .sorted(Comparator.comparing(Incidente::severidad, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Incidente::fechaRegistro))
                .toList();
    }

    @Override
    public Incidente aprobar(Actor actor, String codigo, String comentario) {
        actor.exigirAprobador();
        Incidente i = obtener(codigo);
        i.aprobar(new Decision(true, actor.usuario(), comentario, auditor.ahora()));
        repositorio.guardar(i);
        auditor.registrar(actor, "APROBACION", i.codigo(), "Acción aprobada: " + i.accion().descripcion());
        auditor.notificarUsuario(i.registradoPor(), i.codigo(), "Se aprobó la solución de su incidente " + i.codigo());
        eventos.publicar(new EventoDominio.AccionAutorizada(i.id()));
        return i;
    }

    @Override
    public Incidente rechazar(Actor actor, String codigo, String motivo) {
        actor.exigirAprobador();
        Incidente i = obtener(codigo);
        i.rechazar(new Decision(false, actor.usuario(), motivo, auditor.ahora()));
        repositorio.guardar(i);
        auditor.registrar(actor, "RECHAZO", i.codigo(), "Motivo: " + motivo + " | Escalado a nivel 2");
        auditor.notificarRol(Rol.SOPORTE_TI, i.codigo(), "Incidente " + i.codigo() + " escalado tras rechazo: " + motivo);
        return i;
    }

    private Incidente obtener(String codigo) {
        return repositorio.buscarPorCodigo(codigo == null ? "" : codigo.strip().toUpperCase())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el incidente " + codigo));
    }
}
