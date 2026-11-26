package com.sagit.modulo.incidentes.aplicacion;

import com.sagit.modulo.reportes.dominio.CalculadoraMetricas.ResumenMetricas;
import com.sagit.modulo.incidentes.puerto.entrada.ConsultaIncidentesUseCase.Filtro;

import com.sagit.comun.dominio.RecursoNoEncontradoException;
import com.sagit.modulo.auditoria.dominio.EventoAuditoria;
import com.sagit.modulo.auditoria.puerto.salida.AuditoriaRepository;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.incidentes.dominio.MotorClasificacion;
import com.sagit.modulo.incidentes.puerto.entrada.ConsultaIncidentesUseCase;
import com.sagit.modulo.incidentes.puerto.salida.IncidenteRepository;
import com.sagit.modulo.notificaciones.dominio.Notificacion;
import com.sagit.modulo.notificaciones.puerto.salida.ServicioNotificaciones;
import com.sagit.modulo.reportes.dominio.CalculadoraMetricas;
import com.sagit.modulo.usuarios.dominio.AccesoDenegadoException;
import com.sagit.modulo.usuarios.dominio.Actor;

import java.util.Comparator;
import java.util.List;

/** RF07: consultas con control de acceso por rol (el usuario final solo ve sus incidentes). */
public class ConsultaIncidentesService implements ConsultaIncidentesUseCase {

    private final IncidenteRepository repositorio;
    private final AuditoriaRepository auditoria;
    private final ServicioNotificaciones notificaciones;
    private final CalculadoraMetricas calculadora = new CalculadoraMetricas();

    public ConsultaIncidentesService(IncidenteRepository repositorio, AuditoriaRepository auditoria,
                                     ServicioNotificaciones notificaciones) {
        this.repositorio = repositorio;
        this.auditoria = auditoria;
        this.notificaciones = notificaciones;
    }

    @Override
    public Incidente buscar(Actor actor, String codigo) {
        Incidente i = repositorio.buscarPorCodigo(codigo == null ? "" : codigo.strip().toUpperCase())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el incidente " + codigo));
        if (!actor.rol().esPersonalTi() && !i.registradoPor().equals(actor.usuario())) {
            throw new AccesoDenegadoException("Solo puede consultar sus propios incidentes");
        }
        return i;
    }

    @Override
    public List<Incidente> listar(Actor actor, Filtro f) {
        List<Incidente> base = actor.rol().esPersonalTi()
                ? repositorio.listar() : repositorio.listarPorRegistrador(actor.usuario());
        Filtro filtro = f == null ? Filtro.TODOS : f;
        String texto = filtro.texto() == null ? "" : MotorClasificacion.normalizar(filtro.texto().strip());
        return base.stream()
                .filter(i -> filtro.estado() == null || i.estado() == filtro.estado())
                .filter(i -> filtro.severidad() == null || i.severidad() == filtro.severidad())
                .filter(i -> texto.isEmpty() || MotorClasificacion.normalizar(
                        i.codigo() + " " + i.servicioAfectado() + " " + i.descripcion() + " " + i.registradoPor())
                        .contains(texto))
                .sorted(Comparator.comparing(Incidente::fechaRegistro).reversed())
                .toList();
    }

    @Override
    public List<EventoAuditoria> historial(Actor actor, String codigo) {
        Incidente i = buscar(actor, codigo);
        return auditoria.porIncidente(i.codigo());
    }

    @Override
    public List<EventoAuditoria> auditoriaReciente(Actor actor, int limite) {
        actor.exigirPersonalTi();
        return auditoria.recientes(limite);
    }

    @Override
    public ResumenMetricas metricas(Actor actor) {
        actor.exigirPersonalTi();
        return calculadora.calcular(repositorio.listar());
    }

    @Override
    public List<Notificacion> notificaciones(Actor actor, int limite) {
        return notificaciones.recientes(actor.rol(), actor.usuario(), limite);
    }
}
