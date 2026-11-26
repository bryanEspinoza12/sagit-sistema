package com.sagit.modulo.incidentes.dominio;

import com.sagit.modulo.incidentes.dominio.AccionCorrectiva.NivelRiesgo;


/**
 * RNF06 (confiabilidad): una acción requiere aprobación humana si el incidente es de severidad
 * ALTA o CRÍTICA, o si la acción tiene riesgo ALTO para la infraestructura.
 */
public class PoliticaAprobacion {

    public boolean requiereAprobacion(Severidad severidad, NivelRiesgo riesgo) {
        return (severidad != null && severidad.compareTo(Severidad.ALTA) >= 0) || riesgo == NivelRiesgo.ALTO;
    }
}
