package com.sagit.modulo.ia.dominio;

import com.sagit.modulo.incidentes.dominio.AccionCorrectiva.NivelRiesgo;


/** Artículo de la base de conocimiento: problema conocido, su causa y su solución. */
public record ArticuloConocimiento(String id, String titulo, String categoria, String palabrasClave,
                                   String causa, String solucion, String comando, NivelRiesgo riesgo) {
}
