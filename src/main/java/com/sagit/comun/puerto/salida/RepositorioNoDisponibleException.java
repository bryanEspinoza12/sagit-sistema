package com.sagit.comun.puerto.salida;

/** El almacenamiento no responde (HTTP 503 / mensaje de reintento en la interfaz). */
public class RepositorioNoDisponibleException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public RepositorioNoDisponibleException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
