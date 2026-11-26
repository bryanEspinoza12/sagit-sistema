package com.sagit.modulo.incidentes.dominio;

import java.util.EnumSet;
import java.util.Set;

/** Ciclo de vida del incidente. Cada estado declara a cuáles puede pasar (máquina de estados). */
public enum EstadoIncidente {
    REGISTRADO("Registrado"),
    CLASIFICADO("Clasificado"),
    DIAGNOSTICADO("Diagnosticado"),
    PENDIENTE_APROBACION("Pendiente de aprobación"),
    EN_EJECUCION("En ejecución"),
    EN_VERIFICACION("En verificación"),
    RESUELTO("Resuelto"),
    RECHAZADO("Rechazado"),
    ESCALADO("Escalado");

    private final String etiqueta;

    EstadoIncidente(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String etiqueta() {
        return etiqueta;
    }

    public Set<EstadoIncidente> siguientesPermitidos() {
        return switch (this) {
            case REGISTRADO -> EnumSet.of(CLASIFICADO);
            case CLASIFICADO -> EnumSet.of(DIAGNOSTICADO, ESCALADO);
            case DIAGNOSTICADO -> EnumSet.of(PENDIENTE_APROBACION, EN_EJECUCION, ESCALADO);
            case PENDIENTE_APROBACION -> EnumSet.of(EN_EJECUCION, RECHAZADO);
            case EN_EJECUCION -> EnumSet.of(EN_VERIFICACION, ESCALADO);
            case EN_VERIFICACION -> EnumSet.of(RESUELTO, ESCALADO);
            case RECHAZADO -> EnumSet.of(ESCALADO);
            case ESCALADO -> EnumSet.of(RESUELTO);
            case RESUELTO -> EnumSet.noneOf(EstadoIncidente.class);
        };
    }

    public boolean puedePasarA(EstadoIncidente destino) {
        return siguientesPermitidos().contains(destino);
    }

    public boolean esFinal() {
        return this == RESUELTO;
    }

    /** Estados en los que el incidente necesita atención humana. */
    public boolean requiereAtencion() {
        return this == PENDIENTE_APROBACION || this == ESCALADO;
    }
}
