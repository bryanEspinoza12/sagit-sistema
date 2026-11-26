package com.sagit.comun.dominio;

/** Un dato no cumple las reglas del dominio (HTTP 400 / mensaje en el formulario). */
public class DatosInvalidosException extends SagitException {
    private static final long serialVersionUID = 1L;
    private final String campo;

    public DatosInvalidosException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
