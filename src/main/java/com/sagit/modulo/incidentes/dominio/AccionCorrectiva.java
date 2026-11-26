package com.sagit.modulo.incidentes.dominio;

/** Recomendación de solución (RF04). Indica si requiere aprobación humana antes de ejecutarse. */
public record AccionCorrectiva(String descripcion, String comando, NivelRiesgo riesgo, boolean requiereAprobacion) {

    public enum NivelRiesgo { BAJO, MEDIO, ALTO }

    public AccionCorrectiva {
        if (descripcion == null || descripcion.isBlank()) {
            throw new IllegalArgumentException("La acción correctiva necesita una descripción");
        }
        if (riesgo == null) {
            riesgo = NivelRiesgo.MEDIO;
        }
        comando = comando == null ? "" : comando;
    }
}
