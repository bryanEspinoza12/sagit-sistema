package com.sagit.modulo.incidentes.dominio;

/** Niveles de severidad (RF02). El orden define la prioridad de atención. */
public enum Severidad {
    BAJA, MEDIA, ALTA, CRITICA;

    public Severidad maxima(Severidad otra) {
        return otra == null || this.compareTo(otra) >= 0 ? this : otra;
    }

    public String etiqueta() {
        return this == CRITICA ? "Crítica" : name().charAt(0) + name().substring(1).toLowerCase();
    }
}
