package com.sagit.modulo.incidentes.dominio;

import com.sagit.comun.dominio.SagitException;

/** La misma alerta de la misma fuente y servicio llegó dentro de la ventana de tiempo (HTTP 409). */
public class IncidenteDuplicadoException extends SagitException {
    private static final long serialVersionUID = 1L;

    public IncidenteDuplicadoException(String fuente, String servicio, long minutos) {
        super("Ya existe un incidente de '" + fuente + "' para '" + servicio + "' en los últimos " + minutos + " minutos");
    }
}
