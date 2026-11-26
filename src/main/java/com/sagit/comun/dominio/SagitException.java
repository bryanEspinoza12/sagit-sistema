package com.sagit.comun.dominio;

/** Excepción base de las reglas del negocio. */
public class SagitException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public SagitException(String mensaje) {
        super(mensaje);
    }
}
