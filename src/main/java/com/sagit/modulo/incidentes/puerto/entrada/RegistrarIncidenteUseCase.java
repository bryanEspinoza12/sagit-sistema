package com.sagit.modulo.incidentes.puerto.entrada;

import com.sagit.modulo.incidentes.dominio.DetalleComplejo;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.incidentes.dominio.ProblemaComun;
import com.sagit.modulo.usuarios.dominio.Actor;

import java.util.List;

/** RF01: detectar y registrar incidentes desde el formulario rápido, el detallado o el monitoreo. */
public interface RegistrarIncidenteUseCase {

    record ComandoComun(List<ProblemaComun> problemas, String servicioAfectado, String comentario) {
    }

    record ComandoComplejo(String servicioAfectado, String descripcion, DetalleComplejo detalle) {
    }

    record ComandoAutomatico(String fuente, String servicioAfectado, String descripcion) {
    }

    Incidente registrarComun(Actor actor, ComandoComun comando);

    Incidente registrarComplejo(Actor actor, ComandoComplejo comando);

    Incidente registrarAutomatico(Actor actor, ComandoAutomatico comando);
}
