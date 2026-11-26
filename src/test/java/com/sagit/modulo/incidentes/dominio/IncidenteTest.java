package com.sagit.modulo.incidentes.dominio;

import com.sagit.modulo.incidentes.dominio.AccionCorrectiva.NivelRiesgo;

import com.sagit.comun.dominio.DatosInvalidosException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Reglas del agregado Incidente y de su máquina de estados. */
class IncidenteTest {

    private final IncidenteFactory fabrica = new IncidenteFactory(Clock.fixed(java.time.Instant.now(), java.time.ZoneId.systemDefault()));
    // Reloj fijo: la fecha de registro y "ahora" son el mismo instante, así el MTTR medido es exacto.
    private final LocalDateTime ahora = fabrica.ahora();

    private Incidente diagnosticado(boolean requiereAprobacion) {
        Incidente i = fabrica.crearAutomatico("INC-000001", "Prometheus", "DB-01", "Memoria alta", "monitor");
        i.clasificar(Severidad.ALTA, "Base de datos", ahora);
        i.registrarDiagnostico(new Diagnostico("Caché saturada", 0.8, List.of("KB-001"), ahora), ahora);
        i.proponerAccion(new AccionCorrectiva("Reiniciar", "docker restart", NivelRiesgo.ALTO, requiereAprobacion), ahora);
        return i;
    }

    @Test
    void nuevoIncidenteEmpiezaRegistrado() {
        Incidente i = fabrica.crearComun("INC-000001", List.of(ProblemaComun.IMPRESORA), "Impresora", "", "ana");
        assertEquals(EstadoIncidente.REGISTRADO, i.estado());
        assertEquals("INC-000001", i.codigo());
    }

    @Test
    void problemaComunExigeAlMenosUnaCasilla() {
        assertThrows(DatosInvalidosException.class,
                () -> fabrica.crearComun("INC-000001", List.of(), "PC", "algo", "ana"));
    }

    @Test
    void problemaComplejoExigeJustificacionSuficiente() {
        DatosInvalidosException e = assertThrows(DatosInvalidosException.class,
                () -> new DetalleComplejo(Impacto.AREA, "ayer", "", "corta", false, 3));
        assertEquals("justificacion", e.getCampo());
    }

    @Test
    void accionCriticaQuedaPendienteDeAprobacion() {
        assertEquals(EstadoIncidente.PENDIENTE_APROBACION, diagnosticado(true).estado());
    }

    @Test
    void accionSinAprobacionPasaDirectoAEjecucion() {
        assertEquals(EstadoIncidente.EN_EJECUCION, diagnosticado(false).estado());
    }

    @Test
    void cicloCompletoHastaResuelto() {
        Incidente i = diagnosticado(true);
        i.aprobar(new Decision(true, "admin", "ok", ahora));
        i.registrarEjecucion(true, "ejecutado", ahora);
        i.verificar(true, "CPU 20%", ahora.plusMinutes(5));
        assertEquals(EstadoIncidente.RESUELTO, i.estado());
        assertEquals(5, i.tiempoResolucion().toMinutes());
    }

    @Test
    void rechazoExigeMotivoYEscalaANivelDos() {
        Incidente i = diagnosticado(true);
        assertThrows(DatosInvalidosException.class, () -> i.rechazar(new Decision(false, "admin", "", ahora)));
        i.rechazar(new Decision(false, "admin", "Riesgo en horario laboral", ahora));
        assertEquals(EstadoIncidente.ESCALADO, i.estado());
        assertEquals(2, i.nivelEscalamiento());
    }

    @Test
    void fallaPersistenteEscala() {
        Incidente i = diagnosticado(false);
        i.registrarEjecucion(true, "ok", ahora);
        i.verificar(false, "CPU 98%", ahora);
        assertEquals(EstadoIncidente.ESCALADO, i.estado());
        assertTrue(i.motivoEscalamiento().contains("persiste"));
    }

    @Test
    void noSePuedeAprobarUnIncidenteRegistrado() {
        Incidente i = fabrica.crearAutomatico("INC-000002", "Prometheus", "DB-01", "Memoria alta", "monitor");
        assertThrows(TransicionInvalidaException.class, () -> i.aprobar(new Decision(true, "admin", "", ahora)));
    }

    @Test
    void resolucionManualExigeDescripcion() {
        Incidente i = diagnosticado(true);
        i.rechazar(new Decision(false, "admin", "Muy riesgoso", ahora));
        assertThrows(DatosInvalidosException.class, () -> i.resolverManualmente("corto", ahora));
        i.resolverManualmente("Se amplió la memoria del servidor", ahora);
        assertEquals(EstadoIncidente.RESUELTO, i.estado());
    }
}
