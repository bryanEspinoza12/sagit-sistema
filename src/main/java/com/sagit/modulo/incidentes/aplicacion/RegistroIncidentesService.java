package com.sagit.modulo.incidentes.aplicacion;

import com.sagit.modulo.incidentes.puerto.entrada.RegistrarIncidenteUseCase.ComandoAutomatico;
import com.sagit.modulo.incidentes.puerto.entrada.RegistrarIncidenteUseCase.ComandoComplejo;
import com.sagit.modulo.incidentes.puerto.entrada.RegistrarIncidenteUseCase.ComandoComun;

import com.sagit.comun.aplicacion.Reintentos;
import com.sagit.comun.dominio.DatosInvalidosException;
import com.sagit.comun.dominio.EventoDominio;
import com.sagit.comun.puerto.salida.PublicadorEventos;
import com.sagit.modulo.auditoria.aplicacion.Auditor;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.incidentes.dominio.IncidenteDuplicadoException;
import com.sagit.modulo.incidentes.dominio.IncidenteFactory;
import com.sagit.modulo.incidentes.puerto.entrada.RegistrarIncidenteUseCase;
import com.sagit.modulo.incidentes.puerto.salida.IncidenteRepository;
import com.sagit.modulo.usuarios.dominio.AccesoDenegadoException;
import com.sagit.modulo.usuarios.dominio.Actor;
import com.sagit.modulo.usuarios.dominio.Rol;

import java.time.Duration;
import java.util.function.Function;

/**
 * RF01: registra el incidente y publica IncidenteRegistrado para que los agentes continúen el flujo.
 * Incluye control de duplicados (revisión activa P1) y reintentos ante caídas (P2).
 */
public class RegistroIncidentesService implements RegistrarIncidenteUseCase {

    private final IncidenteFactory factory;
    private final IncidenteRepository repositorio;
    private final PublicadorEventos eventos;
    private final Auditor auditor;
    private final Reintentos reintentos;
    private final Duration ventanaDuplicados;

    public RegistroIncidentesService(IncidenteFactory factory, IncidenteRepository repositorio,
                                     PublicadorEventos eventos, Auditor auditor, Reintentos reintentos,
                                     Duration ventanaDuplicados) {
        this.factory = factory;
        this.repositorio = repositorio;
        this.eventos = eventos;
        this.auditor = auditor;
        this.reintentos = reintentos;
        this.ventanaDuplicados = ventanaDuplicados;
    }

    @Override
    public Incidente registrarComun(Actor actor, ComandoComun c) {
        exigirReportante(actor);
        if (c.problemas() == null || c.problemas().isEmpty()) {
            throw new DatosInvalidosException("problemas", "Marque al menos un problema común");
        }
        return registrar(actor, codigo -> factory.crearComun(codigo, c.problemas(),
                vacioA(c.servicioAfectado(), "Equipo del usuario"), c.comentario(), actor.usuario()));
    }

    @Override
    public Incidente registrarComplejo(Actor actor, ComandoComplejo c) {
        exigirReportante(actor);
        if (c.detalle() == null) {
            throw new DatosInvalidosException("detalle", "Complete el formulario detallado");
        }
        return registrar(actor, codigo -> factory.crearComplejo(codigo, c.servicioAfectado(), c.descripcion(),
                c.detalle(), actor.usuario()));
    }

    @Override
    public Incidente registrarAutomatico(Actor actor, ComandoAutomatico c) {
        if (actor.rol() != Rol.MONITOREO && !actor.rol().esPersonalTi()) {
            throw new AccesoDenegadoException("Solo el sistema de monitoreo o el personal de TI envían alertas");
        }
        Incidente nuevo = registrar(actor, codigo -> {
            Incidente i = factory.crearAutomatico(codigo, c.fuente(), c.servicioAfectado(), c.descripcion(), actor.usuario());
            if (!ventanaDuplicados.isZero() && repositorio.existeReciente(i.fuente(), i.servicioAfectado(),
                    i.fechaRegistro().minus(ventanaDuplicados))) {
                throw new IncidenteDuplicadoException(i.fuente(), i.servicioAfectado(), ventanaDuplicados.toMinutes());
            }
            return i;
        });
        return nuevo;
    }

    /** Usado también por el chatbot. */
    public Incidente registrarDesdeChatbot(Actor actor, String descripcion) {
        exigirReportante(actor);
        return registrar(actor, codigo -> factory.crearDesdeChatbot(codigo, descripcion, actor.usuario()));
    }

    private Incidente registrar(Actor actor, Function<String, Incidente> creador) {
        Incidente incidente = reintentos.ejecutar(() -> {
            Incidente i = creador.apply(repositorio.siguienteCodigo());
            repositorio.guardar(i);
            return i;
        });
        auditor.registrar(actor, "REGISTRO", incidente.codigo(),
                incidente.tipo().etiqueta() + " - " + incidente.servicioAfectado());
        auditor.notificarUsuario(actor.usuario(), incidente.codigo(),
                "Su incidente " + incidente.codigo() + " fue registrado");
        eventos.publicar(new EventoDominio.IncidenteRegistrado(incidente.id()));
        return incidente;
    }

    private static void exigirReportante(Actor actor) {
        if (actor.rol() == Rol.MONITOREO) {
            throw new AccesoDenegadoException("El sistema de monitoreo solo registra alertas automáticas");
        }
    }

    private static String vacioA(String valor, String defecto) {
        return valor == null || valor.isBlank() ? defecto : valor;
    }
}
