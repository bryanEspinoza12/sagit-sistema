package com.sagit.modulo.ia.puerto.salida;

import com.sagit.modulo.incidentes.dominio.AccionCorrectiva;
import com.sagit.modulo.incidentes.dominio.Incidente;


/** Plataforma de ejecución y automatización TI (sistema subordinado del diagrama de contexto). */
public interface PlataformaEjecucion {

    record ResultadoEjecucion(boolean exitosa, String detalle) {
    }

    ResultadoEjecucion ejecutar(Incidente incidente, AccionCorrectiva accion);
}
