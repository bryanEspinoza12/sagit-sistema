package com.sagit.modulo.auditoria.dominio;

import java.time.LocalDateTime;

/** Registro de auditoría de cada acción sobre un incidente o sobre el sistema (RNF05, trazabilidad). */
public record EventoAuditoria(LocalDateTime fecha, String usuario, String accion, String codigoIncidente, String detalle) {

    public EventoAuditoria {
        codigoIncidente = codigoIncidente == null ? "" : codigoIncidente;
        detalle = detalle == null ? "" : detalle;
    }
}
