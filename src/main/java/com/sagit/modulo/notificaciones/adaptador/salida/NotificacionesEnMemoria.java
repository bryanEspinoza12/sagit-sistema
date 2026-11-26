package com.sagit.modulo.notificaciones.adaptador.salida;

import com.sagit.modulo.notificaciones.dominio.Notificacion;
import com.sagit.modulo.notificaciones.puerto.salida.ServicioNotificaciones;
import com.sagit.modulo.usuarios.dominio.Rol;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.logging.Logger;

/**
 * Bandeja de notificaciones dentro del sistema (se muestran en la interfaz) y en el log.
 * Otro adaptador podría enviarlas por correo o Microsoft Teams sin cambiar el núcleo.
 */
public class NotificacionesEnMemoria implements ServicioNotificaciones {

    private static final Logger LOG = Logger.getLogger(NotificacionesEnMemoria.class.getName());
    private static final int MAXIMO = 500;
    private final Deque<Notificacion> bandeja = new ArrayDeque<>();

    @Override
    public synchronized void notificar(Notificacion n) {
        bandeja.addFirst(n);
        while (bandeja.size() > MAXIMO) {
            bandeja.removeLast();
        }
        LOG.fine(() -> "[NOTIFICACION] " + (n.paraRol() != null ? n.paraRol() : n.paraUsuario()) + ": " + n.mensaje());
    }

    @Override
    public synchronized List<Notificacion> recientes(Rol rol, String usuario, int limite) {
        return bandeja.stream().filter(n -> n.esPara(rol, usuario)).limit(limite).toList();
    }
}
