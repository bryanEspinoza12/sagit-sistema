package com.sagit.modulo.ia.aplicacion;

import com.sagit.modulo.ia.puerto.salida.MonitoreoMetricas.EstadoMetricas;
import com.sagit.modulo.ia.puerto.salida.PlataformaEjecucion.ResultadoEjecucion;

import com.sagit.comun.dominio.EventoDominio;
import com.sagit.comun.puerto.entrada.ManejadorEventos;
import com.sagit.modulo.auditoria.aplicacion.Auditor;
import com.sagit.modulo.ia.puerto.salida.MonitoreoMetricas;
import com.sagit.modulo.ia.puerto.salida.PlataformaEjecucion;
import com.sagit.modulo.incidentes.dominio.EstadoIncidente;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.incidentes.puerto.salida.IncidenteRepository;
import com.sagit.modulo.usuarios.dominio.Actor;
import com.sagit.modulo.usuarios.dominio.Rol;


/** Agente de ejecución y verificación (RF05 ejecución, RF06): reacciona a AccionAutorizada. */
public class AgenteEjecucionVerificacion implements ManejadorEventos {

    private final IncidenteRepository repositorio;
    private final PlataformaEjecucion plataforma;
    private final MonitoreoMetricas monitoreo;
    private final Auditor auditor;

    public AgenteEjecucionVerificacion(IncidenteRepository repositorio, PlataformaEjecucion plataforma,
                                       MonitoreoMetricas monitoreo, Auditor auditor) {
        this.repositorio = repositorio;
        this.plataforma = plataforma;
        this.monitoreo = monitoreo;
        this.auditor = auditor;
    }

    @Override
    public boolean atiende(EventoDominio evento) {
        return evento instanceof EventoDominio.AccionAutorizada;
    }

    @Override
    public void manejar(EventoDominio evento) {
        Incidente i = repositorio.buscarPorId(evento.idIncidente()).orElse(null);
        if (i == null || i.estado() != EstadoIncidente.EN_EJECUCION) {
            return;
        }
        ResultadoEjecucion r = plataforma.ejecutar(i, i.accion());
        i.registrarEjecucion(r.exitosa(), r.detalle(), auditor.ahora());
        repositorio.guardar(i);
        auditor.registrar(Actor.SISTEMA, "EJECUCION", i.codigo(), (r.exitosa() ? "Exitosa: " : "Fallida: ") + r.detalle());
        if (!r.exitosa()) {
            notificarEscalado(i);
            return;
        }
        EstadoMetricas m = monitoreo.consultar(i.servicioAfectado());
        i.verificar(m.normal(), m.detalle(), auditor.ahora());
        repositorio.guardar(i);
        auditor.registrar(Actor.SISTEMA, "VERIFICACION", i.codigo(),
                (m.normal() ? "Métricas normalizadas: " : "Falla persistente: ") + m.detalle());
        if (i.estado() == EstadoIncidente.RESUELTO) {
            auditor.notificarUsuario(i.registradoPor(), i.codigo(), "Su incidente " + i.codigo() + " fue resuelto");
        } else {
            notificarEscalado(i);
        }
    }

    private void notificarEscalado(Incidente i) {
        auditor.notificarRol(Rol.SOPORTE_TI, i.codigo(), "Incidente " + i.codigo() + " escalado: " + i.motivoEscalamiento());
    }
}
