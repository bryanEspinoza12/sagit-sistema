package com.sagit.modulo.incidentes.dominio;

import java.time.LocalDateTime;
import java.util.List;

/** Resultado del diagnóstico RAG (RF03): causa raíz probable, confianza y artículos de referencia. */
public record Diagnostico(String causaRaiz, double confianza, List<String> articulos, LocalDateTime fecha) {

    public Diagnostico {
        if (causaRaiz == null || causaRaiz.isBlank()) {
            throw new IllegalArgumentException("El diagnóstico necesita una causa raíz");
        }
        if (confianza < 0 || confianza > 1) {
            throw new IllegalArgumentException("La confianza debe estar entre 0 y 1");
        }
        articulos = articulos == null ? List.of() : List.copyOf(articulos);
    }

    public int confianzaPorcentaje() {
        return (int) Math.round(confianza * 100);
    }
}
