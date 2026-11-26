package com.sagit.modulo.incidentes.aplicacion;

import com.sagit.modulo.incidentes.puerto.entrada.ConsultaIncidentesUseCase.Filtro;
import com.sagit.modulo.incidentes.puerto.entrada.RegistrarIncidenteUseCase.ComandoAutomatico;
import com.sagit.modulo.incidentes.puerto.entrada.RegistrarIncidenteUseCase.ComandoComplejo;
import com.sagit.modulo.incidentes.puerto.entrada.RegistrarIncidenteUseCase.ComandoComun;

import com.sagit.comun.configuracion.Configuracion;
import com.sagit.comun.configuracion.Contenedor;
import com.sagit.comun.configuracion.DatosIniciales;
import com.sagit.modulo.incidentes.dominio.DetalleComplejo;
import com.sagit.modulo.incidentes.dominio.EstadoIncidente;
import com.sagit.modulo.incidentes.dominio.Impacto;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.incidentes.dominio.IncidenteDuplicadoException;
import com.sagit.modulo.incidentes.dominio.ProblemaComun;
import com.sagit.modulo.usuarios.dominio.AccesoDenegadoException;
import com.sagit.modulo.usuarios.dominio.Actor;
import com.sagit.modulo.usuarios.dominio.CredencialesInvalidasException;
import com.sagit.modulo.usuarios.dominio.Rol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Flujo completo RF01–RF08 con adaptadores en memoria y bus síncrono (infraestructura siempre exitosa). */
class FlujoAtencionTest {

    private Contenedor c;
    private Actor admin;
    private Actor soporte;
    private Actor usuario;
    private Actor monitoreo;

    @BeforeEach
    void preparar() {
        System.setProperty("repositorio.tipo", "memoria");
        System.setProperty("datos.demo", "false");
        System.setProperty("simulacion.retardo.ms", "0");
        System.setProperty("simulacion.exito", "1.0");
        System.setProperty("simulacion.recuperacion", "1.0");
        c = new Contenedor(new Configuracion(), true);
        DatosIniciales.cargar(c);
        admin = c.autenticacion.iniciarSesion("admin", "Admin123*");
        soporte = c.autenticacion.iniciarSesion("soporte", "Soporte123*");
        usuario = c.autenticacion.iniciarSesion("usuario", "Usuario123*");
        monitoreo = c.autenticacion.iniciarSesion("monitoreo", "Monitoreo123*");
    }

    private Incidente estado(String codigo) {
        return c.consulta.buscar(admin, codigo);
    }

    @Test
    void problemaComunSeResuelveAutomaticamente() {
        Incidente i = c.registro.registrarComun(usuario,
                new ComandoComun(List.of(ProblemaComun.IMPRESORA), "Impresora 2do piso", ""));
        Incidente fin = estado(i.codigo());
        assertEquals(EstadoIncidente.RESUELTO, fin.estado());
        assertTrue(fin.diagnostico().confianza() > 0.35);
        assertEquals(6, c.consulta.historial(admin, i.codigo()).size()); // registro, clasificación, diagnóstico, recomendación, ejecución, verificación
    }

    @Test
    void alertaCriticaEsperaAprobacionYLuegoSeResuelve() {
        Incidente i = c.registro.registrarAutomatico(monitoreo, new ComandoAutomatico("Prometheus",
                "API-Gateway", "El API Gateway no responde (caída)"));
        assertEquals(EstadoIncidente.PENDIENTE_APROBACION, estado(i.codigo()).estado());
        assertEquals(1, c.aprobacion.pendientes(admin).size());
        c.aprobacion.aprobar(admin, i.codigo(), "Proceder");
        assertEquals(EstadoIncidente.RESUELTO, estado(i.codigo()).estado());
    }

    @Test
    void rechazoEscalaYSoporteLoResuelve() {
        Incidente i = c.registro.registrarComplejo(usuario, new ComandoComplejo("Base de datos de ventas",
                "Conexiones agotadas en la base de datos", new DetalleComplejo(Impacto.ORGANIZACION, "hoy 9:00",
                "Reinicié la aplicación", "Nadie puede facturar y la base de datos rechaza conexiones", true, 120)));
        c.aprobacion.rechazar(admin, i.codigo(), "No reiniciar en horario de facturación");
        assertEquals(EstadoIncidente.ESCALADO, estado(i.codigo()).estado());
        assertEquals(2, estado(i.codigo()).nivelEscalamiento());
        c.atencion.resolverManualmente(soporte, i.codigo(), "Se terminaron las sesiones bloqueadas manualmente");
        assertEquals(EstadoIncidente.RESUELTO, estado(i.codigo()).estado());
    }

    @Test
    void sinCoincidenciasSeEscalaASoporte() {
        Incidente i = c.registro.registrarAutomatico(monitoreo, new ComandoAutomatico("Prometheus",
                "Sensor-Temperatura", "Lectura xq7 fuera de rango zeta"));
        assertEquals(EstadoIncidente.ESCALADO, estado(i.codigo()).estado());
        assertTrue(c.consulta.notificaciones(soporte, 10).stream().anyMatch(n -> n.codigoIncidente().equals(i.codigo())));
    }

    @Test
    void alertaDuplicadaSeRechaza() {
        ComandoAutomatico cmd = new ComandoAutomatico("Prometheus", "DB-01", "High Memory Usage Alert (> 95%)");
        c.registro.registrarAutomatico(monitoreo, cmd);
        assertThrows(IncidenteDuplicadoException.class, () -> c.registro.registrarAutomatico(monitoreo, cmd));
    }

    @Test
    void usuarioFinalNoApruebaNiVeTicketsAjenos() {
        Incidente ajeno = c.registro.registrarAutomatico(monitoreo, new ComandoAutomatico("Prometheus",
                "API-Gateway", "El API Gateway no responde (caída)"));
        assertThrows(AccesoDenegadoException.class, () -> c.aprobacion.aprobar(usuario, ajeno.codigo(), ""));
        assertThrows(AccesoDenegadoException.class, () -> c.consulta.buscar(usuario, ajeno.codigo()));
        assertEquals(0, c.consulta.listar(usuario, Filtro.TODOS).size());
        assertThrows(AccesoDenegadoException.class, () -> c.consulta.metricas(usuario));
    }

    @Test
    void cuentaSeBloqueaTrasCincoIntentos() {
        for (int k = 0; k < 5; k++) {
            assertThrows(CredencialesInvalidasException.class, () -> c.autenticacion.iniciarSesion("usuario", "mala"));
        }
        CredencialesInvalidasException e = assertThrows(CredencialesInvalidasException.class,
                () -> c.autenticacion.iniciarSesion("usuario", "Usuario123*"));
        assertTrue(e.getMessage().contains("bloqueada"));
        c.gestionUsuarios.cambiarEstado(admin, "usuario", true);
        assertEquals(Rol.USUARIO_FINAL, c.autenticacion.iniciarSesion("usuario", "Usuario123*").rol());
    }

    @Test
    void chatbotConsultaYReporta() {
        var r = c.chatbot.responder(usuario, "reportar el sistema de planillas no carga desde hoy");
        assertTrue(r.codigoIncidente() != null);
        var estadoTicket = c.chatbot.responder(usuario, r.codigoIncidente());
        assertTrue(estadoTicket.texto().contains(r.codigoIncidente()));
        assertTrue(c.chatbot.responder(usuario, "mi impresora no imprime nada").texto().contains("impresora"));
    }

    @Test
    void metricasCuentanResueltos() {
        c.registro.registrarComun(usuario, new ComandoComun(List.of(ProblemaComun.OLVIDE_CONTRASENA), "", ""));
        var m = c.consulta.metricas(soporte);
        assertEquals(1, m.total());
        assertEquals(1, m.resueltos());
    }

    @Test
    void soloElAdministradorCreaUsuarios() {
        assertThrows(AccesoDenegadoException.class,
                () -> c.gestionUsuarios.crear(soporte, "nuevo", "Nuevo", Rol.SOPORTE_TI, "Clave1234"));
        c.gestionUsuarios.crear(admin, "nuevo", "Nuevo Usuario", Rol.SOPORTE_TI, "Clave1234");
        assertEquals(Rol.SOPORTE_TI, c.autenticacion.iniciarSesion("nuevo", "Clave1234").rol());
    }
}
