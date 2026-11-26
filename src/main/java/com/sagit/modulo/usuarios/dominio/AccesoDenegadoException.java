package com.sagit.modulo.usuarios.dominio;

import com.sagit.comun.dominio.SagitException;

/** El rol del actor no permite la operación (HTTP 403). */
public class AccesoDenegadoException extends SagitException {
    private static final long serialVersionUID = 1L;

    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
