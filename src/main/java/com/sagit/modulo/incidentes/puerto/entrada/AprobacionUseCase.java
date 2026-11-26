package com.sagit.modulo.incidentes.puerto.entrada;

import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.usuarios.dominio.Actor;

import java.util.List;

/** RF05: el Administrador de TI aprueba o rechaza las acciones correctivas críticas. */
public interface AprobacionUseCase {

    List<Incidente> pendientes(Actor actor);

    Incidente aprobar(Actor actor, String codigo, String comentario);

    Incidente rechazar(Actor actor, String codigo, String motivo);
}
