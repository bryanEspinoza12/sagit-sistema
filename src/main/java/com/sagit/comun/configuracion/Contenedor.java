package com.sagit.comun.configuracion;

import com.sagit.comun.adaptador.salida.evento.BusEventosAsincrono;
import com.sagit.comun.aplicacion.Reintentos;
import com.sagit.comun.fabrica.FabricaAgentes;
import com.sagit.comun.fabrica.FabricaBusEventos;
import com.sagit.comun.fabrica.FabricaRepositorios;
import com.sagit.comun.puerto.salida.PublicadorEventos;
import com.sagit.modulo.auditoria.aplicacion.Auditor;
import com.sagit.modulo.auditoria.puerto.salida.AuditoriaRepository;
import com.sagit.modulo.ia.adaptador.salida.conocimiento.BaseConocimientoLocal;
import com.sagit.modulo.ia.adaptador.salida.infraestructura.MonitoreoPrometheusSimulado;
import com.sagit.modulo.ia.adaptador.salida.infraestructura.PlataformaEjecucionSimulada;
import com.sagit.modulo.ia.adaptador.salida.infraestructura.SimuladorInfraestructura;
import com.sagit.modulo.ia.puerto.salida.BaseConocimiento;
import com.sagit.modulo.ia.puerto.salida.MonitoreoMetricas;
import com.sagit.modulo.ia.puerto.salida.PlataformaEjecucion;
import com.sagit.modulo.incidentes.aplicacion.AprobacionService;
import com.sagit.modulo.incidentes.aplicacion.AtencionIncidenteService;
import com.sagit.modulo.incidentes.aplicacion.ChatbotService;
import com.sagit.modulo.incidentes.aplicacion.ConsultaIncidentesService;
import com.sagit.modulo.incidentes.aplicacion.RegistroIncidentesService;
import com.sagit.modulo.incidentes.dominio.IncidenteFactory;
import com.sagit.modulo.incidentes.puerto.entrada.AprobacionUseCase;
import com.sagit.modulo.incidentes.puerto.entrada.AtencionIncidenteUseCase;
import com.sagit.modulo.incidentes.puerto.entrada.ChatbotUseCase;
import com.sagit.modulo.incidentes.puerto.entrada.ConsultaIncidentesUseCase;
import com.sagit.modulo.incidentes.puerto.entrada.RegistrarIncidenteUseCase;
import com.sagit.modulo.incidentes.puerto.salida.IncidenteRepository;
import com.sagit.modulo.notificaciones.adaptador.salida.NotificacionesEnMemoria;
import com.sagit.modulo.notificaciones.puerto.salida.ServicioNotificaciones;
import com.sagit.modulo.usuarios.adaptador.salida.seguridad.CifradorPbkdf2;
import com.sagit.modulo.usuarios.aplicacion.AutenticacionService;
import com.sagit.modulo.usuarios.aplicacion.GestionUsuariosService;
import com.sagit.modulo.usuarios.puerto.entrada.AutenticacionUseCase;
import com.sagit.modulo.usuarios.puerto.entrada.GestionUsuariosUseCase;
import com.sagit.modulo.usuarios.puerto.salida.CifradorClaves;
import com.sagit.modulo.usuarios.puerto.salida.UsuarioRepository;

import java.time.Clock;
import java.time.Duration;

/**
 * Raíz de composición: el ÚNICO lugar que conoce a la vez los adaptadores y el núcleo.
 * Usa fábricas (Abstract Factory / Factory Method) para crear los adaptadores, el bus y los agentes,
 * y los inyecta por constructor en los casos de uso.
 */
public class Contenedor {

    public final Configuracion cfg;
    public final Clock reloj;
    public final IncidenteRepository incidentes;
    public final UsuarioRepository usuarios;
    public final AuditoriaRepository auditoria;
    public final CifradorClaves cifrador;
    public final ServicioNotificaciones notificaciones;
    public final BaseConocimiento conocimiento;
    public final PublicadorEventos bus;

    public final AutenticacionUseCase autenticacion;
    public final GestionUsuariosUseCase gestionUsuarios;
    public final RegistrarIncidenteUseCase registro;
    public final AprobacionUseCase aprobacion;
    public final AtencionIncidenteUseCase atencion;
    public final ConsultaIncidentesUseCase consulta;
    public final ChatbotUseCase chatbot;

    public Contenedor(Configuracion cfg, boolean busSincrono) {
        this.cfg = cfg;
        this.reloj = Clock.systemDefaultZone();

        // ---------------- adaptadores de salida: Abstract Factory según repositorio.tipo
        FabricaRepositorios fabrica = FabricaRepositorios.para(cfg);
        incidentes = fabrica.crearIncidentes();
        usuarios = fabrica.crearUsuarios();
        auditoria = fabrica.crearAuditoria();
        cifrador = new CifradorPbkdf2();
        notificaciones = new NotificacionesEnMemoria();
        conocimiento = BaseConocimientoLocal.desdeRecurso("/conocimiento.txt");
        SimuladorInfraestructura sim = new SimuladorInfraestructura(cfg.entero("simulacion.semilla", 0),
                cfg.decimal("simulacion.exito", 0.9), cfg.decimal("simulacion.recuperacion", 0.85),
                cfg.entero("simulacion.retardo.ms", 300));
        PlataformaEjecucion plataforma = new PlataformaEjecucionSimulada(sim);
        MonitoreoMetricas monitoreo = new MonitoreoPrometheusSimulado(sim);

        // ---------------- bus de eventos: Factory Method
        FabricaBusEventos.Bus creado = FabricaBusEventos.crear(busSincrono);
        bus = creado.publicador();

        // ---------------- núcleo: casos de uso y agentes
        Auditor auditor = new Auditor(auditoria, notificaciones, reloj);
        double umbral = cfg.decimal("diagnostico.umbral", 0.35);
        RegistroIncidentesService registroService = new RegistroIncidentesService(new IncidenteFactory(reloj),
                incidentes, bus, auditor,
                new Reintentos(cfg.entero("repositorio.reintentos", 3), cfg.entero("repositorio.espera.ms", 200)),
                Duration.ofMinutes(cfg.entero("regla.duplicados.minutos", 5)));
        registro = registroService;
        autenticacion = new AutenticacionService(usuarios, cifrador, auditor);
        gestionUsuarios = new GestionUsuariosService(usuarios, cifrador, auditor);
        aprobacion = new AprobacionService(incidentes, bus, auditor);
        atencion = new AtencionIncidenteService(incidentes, auditor);
        consulta = new ConsultaIncidentesService(incidentes, auditoria, notificaciones);
        chatbot = new ChatbotService(incidentes, registroService, conocimiento, umbral);

        // ---------------- agentes de IA: Factory
        FabricaAgentes.crear(incidentes, conocimiento, bus, auditor, umbral, plataforma, monitoreo)
                .forEach(creado.suscribir());
    }

    /** Espera a que los agentes terminen (solo con bus asíncrono). */
    public void esperarAgentes(long maxMs) {
        if (bus instanceof BusEventosAsincrono b) {
            try {
                b.esperarInactividad(maxMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
