package com.sagit.modulo.incidentes.puerto.entrada;

import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.usuarios.dominio.Actor;


/** RF06: el personal de TI cierra manualmente los incidentes escalados. */
public interface AtencionIncidenteUseCase {

    Incidente resolverManualmente(Actor actor, String codigo, String solucion);
}
