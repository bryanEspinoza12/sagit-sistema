package com.sagit.modulo.usuarios.dominio;

import com.sagit.comun.dominio.SagitException;

/** Usuario o contraseña incorrectos, cuenta inactiva o bloqueada (HTTP 401). */
public class CredencialesInvalidasException extends SagitException {
    private static final long serialVersionUID = 1L;

    public CredencialesInvalidasException(String mensaje) {
        super(mensaje);
    }
}
