package com.sagit.comun.puerto.salida;

import com.sagit.comun.dominio.EventoDominio;


/** Event Bus (decisión arquitectónica 2 del Lab S01). Adaptadores: memoria síncrona/asíncrona o Kafka. */
public interface PublicadorEventos {

    void publicar(EventoDominio evento);
}
