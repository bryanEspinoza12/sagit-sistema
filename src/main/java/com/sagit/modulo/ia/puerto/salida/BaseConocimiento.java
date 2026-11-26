package com.sagit.modulo.ia.puerto.salida;

import com.sagit.modulo.ia.dominio.ArticuloConocimiento;

import java.util.List;

/**
 * Base de conocimiento para el diagnóstico RAG (RF03). El adaptador actual es local;
 * otro adaptador puede usar Qdrant y Ollama sin cambiar el núcleo (RNF04).
 */
public interface BaseConocimiento {

    record Coincidencia(ArticuloConocimiento articulo, double similitud) {
    }

    /** Artículos más parecidos al texto, ordenados de mayor a menor similitud (0 a 1). */
    List<Coincidencia> buscar(String texto, int maximo);
}
