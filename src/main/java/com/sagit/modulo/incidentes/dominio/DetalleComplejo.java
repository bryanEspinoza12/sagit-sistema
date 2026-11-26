package com.sagit.modulo.incidentes.dominio;

import com.sagit.comun.dominio.DatosInvalidosException;


/**
 * Información del formulario detallado para problemas complejos.
 * La justificación ("por qué es complejo / qué impacto tiene") es obligatoria.
 */
public record DetalleComplejo(Impacto impacto, String desdeCuando, String pasosIntentados,
                              String justificacion, boolean servicioCritico, int usuariosAfectados) {

    public static final int MIN_JUSTIFICACION = 20;

    public DetalleComplejo {
        if (impacto == null) {
            throw new DatosInvalidosException("impacto", "Indique a quiénes afecta el problema");
        }
        if (desdeCuando == null || desdeCuando.isBlank()) {
            throw new DatosInvalidosException("desdeCuando", "Indique desde cuándo ocurre el problema");
        }
        if (justificacion == null || justificacion.strip().length() < MIN_JUSTIFICACION) {
            throw new DatosInvalidosException("justificacion",
                    "Explique por qué el problema es complejo (mínimo " + MIN_JUSTIFICACION + " caracteres)");
        }
        if (usuariosAfectados < 1) {
            throw new DatosInvalidosException("usuariosAfectados", "Debe haber al menos un usuario afectado");
        }
        desdeCuando = desdeCuando.strip();
        pasosIntentados = pasosIntentados == null ? "" : pasosIntentados.strip();
        justificacion = justificacion.strip();
    }
}
