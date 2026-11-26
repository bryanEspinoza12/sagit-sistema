package com.sagit.comun.dominio;

/** El incidente o usuario solicitado no existe (HTTP 404). */
public class RecursoNoEncontradoException extends SagitException {
    private static final long serialVersionUID = 1L;

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
