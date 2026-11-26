package com.sagit.modulo.incidentes.dominio;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

/**
 * Factory Method: único lugar que decide el identificador, la fecha y el estado inicial «REGISTRADO».
 */
public class IncidenteFactory {

    private final Clock reloj;

    public IncidenteFactory(Clock reloj) {
        this.reloj = reloj;
    }

    public LocalDateTime ahora() {
        return LocalDateTime.now(reloj).truncatedTo(ChronoUnit.MILLIS);
    }

    public Incidente crearComun(String codigo, List<ProblemaComun> problemas, String servicio,
                                String comentario, String registradoPor) {
        String descripcion = (comentario == null || comentario.isBlank())
                ? problemas.stream().map(ProblemaComun::descripcion).reduce((a, b) -> a + "; " + b).orElse("")
                : comentario;
        return nuevo(codigo, TipoReporte.COMUN, "Portal TI", servicio, descripcion, problemas, null, registradoPor);
    }

    public Incidente crearComplejo(String codigo, String servicio, String descripcion, DetalleComplejo detalle,
                                   String registradoPor) {
        return nuevo(codigo, TipoReporte.COMPLEJO, "Portal TI", servicio, descripcion, List.of(), detalle, registradoPor);
    }

    public Incidente crearAutomatico(String codigo, String fuente, String servicio, String descripcion,
                                     String registradoPor) {
        return nuevo(codigo, TipoReporte.AUTOMATICO, fuente, servicio, descripcion, List.of(), null, registradoPor);
    }

    public Incidente crearDesdeChatbot(String codigo, String descripcion, String registradoPor) {
        return nuevo(codigo, TipoReporte.CHATBOT, "Chatbot", "Por determinar", descripcion, List.of(), null, registradoPor);
    }

    private Incidente nuevo(String codigo, TipoReporte tipo, String fuente, String servicio, String descripcion,
                            List<ProblemaComun> problemas, DetalleComplejo detalle, String registradoPor) {
        LocalDateTime ahora = ahora();
        return new Incidente(UUID.randomUUID().toString().toUpperCase(), codigo, tipo, fuente, servicio,
                descripcion, problemas, detalle, registradoPor, ahora, EstadoIncidente.REGISTRADO,
                null, null, null, null, null, null, 0, null, null, null, ahora);
    }
}
