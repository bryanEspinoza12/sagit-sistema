package com.sagit.modulo.incidentes.puerto.entrada;

import com.sagit.modulo.usuarios.dominio.Actor;


/** RF08: el usuario final reporta problemas y consulta el estado de sus tickets conversando. */
public interface ChatbotUseCase {

    record Respuesta(String texto, String codigoIncidente) {
    }

    Respuesta responder(Actor actor, String mensaje);
}
