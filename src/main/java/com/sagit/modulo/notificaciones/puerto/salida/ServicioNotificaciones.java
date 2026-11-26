package com.sagit.modulo.notificaciones.puerto.salida;

import com.sagit.modulo.notificaciones.dominio.Notificacion;
import com.sagit.modulo.usuarios.dominio.Rol;

import java.util.List;

/** Servicio de notificaciones y comunicaciones (sistema par del diagrama de contexto). */
public interface ServicioNotificaciones {

    void notificar(Notificacion notificacion);

    List<Notificacion> recientes(Rol rol, String usuario, int limite);
}
