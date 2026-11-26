package com.sagit.comun.puerto.entrada;

import com.sagit.comun.dominio.EventoDominio;


/** Puerto de entrada para los eventos del bus: lo implementan los agentes del SA-GIT. */
public interface ManejadorEventos {

    boolean atiende(EventoDominio evento);

    void manejar(EventoDominio evento);
}
