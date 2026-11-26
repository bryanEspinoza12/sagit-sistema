package com.sagit.modulo.incidentes.aplicacion;

import com.sagit.comun.dominio.RecursoNoEncontradoException;
import com.sagit.modulo.auditoria.aplicacion.Auditor;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.incidentes.puerto.entrada.AtencionIncidenteUseCase;
import com.sagit.modulo.incidentes.puerto.salida.IncidenteRepository;
import com.sagit.modulo.usuarios.dominio.Actor;


/** RF06: cierre manual de incidentes escalados por el personal de TI. */
public class AtencionIncidenteService implements AtencionIncidenteUseCase {

    private final IncidenteRepository repositorio;
    private final Auditor auditor;

    public AtencionIncidenteService(IncidenteRepository repositorio, Auditor auditor) {
        this.repositorio = repositorio;
        this.auditor = auditor;
    }

    @Override
    public Incidente resolverManualmente(Actor actor, String codigo, String solucion) {
        actor.exigirPersonalTi();
        Incidente i = repositorio.buscarPorCodigo(codigo == null ? "" : codigo.strip().toUpperCase())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el incidente " + codigo));
        i.resolverManualmente(solucion, auditor.ahora());
        repositorio.guardar(i);
        auditor.registrar(actor, "RESOLUCION_MANUAL", i.codigo(), solucion);
        auditor.notificarUsuario(i.registradoPor(), i.codigo(), "Su incidente " + i.codigo() + " fue resuelto");
        return i;
    }
}
