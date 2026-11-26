package com.sagit.modulo.incidentes.dominio;

import com.sagit.comun.dominio.SagitException;


/** Se intentó un cambio de estado que el ciclo de vida no permite (HTTP 409). */
public class TransicionInvalidaException extends SagitException {
    private static final long serialVersionUID = 1L;

    public TransicionInvalidaException(String codigo, EstadoIncidente actual, EstadoIncidente destino) {
        super("El incidente " + codigo + " está en estado " + actual.etiqueta()
                + " y no puede pasar a " + destino.etiqueta());
    }
}
