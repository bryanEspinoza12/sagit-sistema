package com.sagit.modulo.incidentes.dominio;

import java.time.LocalDateTime;

/** Decisión del Administrador de TI sobre una acción crítica (RF05). Queda registrada para auditoría. */
public record Decision(boolean aprobada, String decididoPor, String motivo, LocalDateTime fecha) {

    public Decision {
        if (decididoPor == null || decididoPor.isBlank() || fecha == null) {
            throw new IllegalArgumentException("La decisión necesita responsable y fecha");
        }
        motivo = motivo == null ? "" : motivo.strip();
    }
}
