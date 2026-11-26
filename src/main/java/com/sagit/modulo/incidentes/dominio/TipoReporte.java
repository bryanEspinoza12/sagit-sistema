package com.sagit.modulo.incidentes.dominio;

/** Origen del incidente. */
public enum TipoReporte {
    /** Problema frecuente marcado en el formulario rápido. */
    COMUN("Problema común"),
    /** Problema complejo descrito en el formulario detallado. */
    COMPLEJO("Problema complejo"),
    /** Alerta enviada por el sistema de monitoreo a la API. */
    AUTOMATICO("Alerta de monitoreo"),
    /** Reporte hecho desde el chatbot. */
    CHATBOT("Chatbot");

    private final String etiqueta;

    TipoReporte(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String etiqueta() {
        return etiqueta;
    }
}
