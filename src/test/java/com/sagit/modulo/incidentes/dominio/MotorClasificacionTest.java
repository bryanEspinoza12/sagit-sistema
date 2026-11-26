package com.sagit.modulo.incidentes.dominio;

import com.sagit.modulo.incidentes.dominio.AccionCorrectiva.NivelRiesgo;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.util.List;
import org.junit.jupiter.api.Test;

/** RF02 (clasificación) y RNF06 (política de aprobación). */
class MotorClasificacionTest {

    private final IncidenteFactory f = new IncidenteFactory(Clock.systemDefaultZone());
    private final MotorClasificacion motor = new MotorClasificacion();

    @Test
    void comunTomaLaMayorSeveridadMarcada() {
        var i = f.crearComun("INC-1", List.of(ProblemaComun.IMPRESORA, ProblemaComun.VIRUS), "PC", "", "ana");
        var c = motor.clasificar(i);
        assertEquals(Severidad.ALTA, c.severidad());
        assertEquals("Seguridad", c.categoria());
    }

    @Test
    void complejoEnServicioCriticoEsCritico() {
        var i = f.crearComplejo("INC-2", "ERP", "No abre", new DetalleComplejo(Impacto.UN_USUARIO, "hoy", "",
                "El sistema de facturación no funciona para nadie", true, 1), "ana");
        assertEquals(Severidad.CRITICA, motor.clasificar(i).severidad());
    }

    @Test
    void complejoQueAfectaAUnAreaEsAlto() {
        var i = f.crearComplejo("INC-3", "ERP", "No abre", new DetalleComplejo(Impacto.AREA, "hoy", "",
                "Toda el área de ventas no puede registrar pedidos", false, 8), "ana");
        assertEquals(Severidad.ALTA, motor.clasificar(i).severidad());
    }

    @Test
    void alertaDeCaidaEsCritica() {
        var i = f.crearAutomatico("INC-4", "Prometheus", "API-Gateway", "El servicio no responde (caída)", "monitor");
        assertEquals(Severidad.CRITICA, motor.clasificar(i).severidad());
    }

    @Test
    void alertaDeMemoriaAltaEsAlta() {
        var i = f.crearAutomatico("INC-5", "Prometheus", "Database-Cluster-01", "High Memory Usage Alert (> 95%)", "monitor");
        var c = motor.clasificar(i);
        assertEquals(Severidad.ALTA, c.severidad());
        assertEquals("Base de datos", c.categoria());
    }

    @Test
    void politicaDeAprobacion() {
        PoliticaAprobacion p = new PoliticaAprobacion();
        assertEquals(true, p.requiereAprobacion(Severidad.CRITICA, NivelRiesgo.BAJO));
        assertEquals(true, p.requiereAprobacion(Severidad.BAJA, NivelRiesgo.ALTO));
        assertEquals(false, p.requiereAprobacion(Severidad.MEDIA, NivelRiesgo.MEDIO));
    }
}
