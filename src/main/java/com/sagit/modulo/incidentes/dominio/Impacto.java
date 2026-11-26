package com.sagit.modulo.incidentes.dominio;

/** Alcance del problema complejo, usado para clasificar la severidad. */
public enum Impacto {
    UN_USUARIO("Solo a mí", Severidad.MEDIA),
    AREA("A mi área o equipo de trabajo", Severidad.ALTA),
    ORGANIZACION("A toda la organización", Severidad.CRITICA);

    private final String etiqueta;
    private final Severidad severidad;

    Impacto(String etiqueta, Severidad severidad) {
        this.etiqueta = etiqueta;
        this.severidad = severidad;
    }

    public String etiqueta() {
        return etiqueta;
    }

    public Severidad severidad() {
        return severidad;
    }
}
