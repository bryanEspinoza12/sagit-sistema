package com.sagit.modulo.auditoria.aplicacion;

import com.sagit.modulo.auditoria.dominio.EventoAuditoria;
import com.sagit.modulo.auditoria.puerto.salida.AuditoriaRepository;
import com.sagit.modulo.notificaciones.dominio.Notificacion;
import com.sagit.modulo.notificaciones.puerto.salida.ServicioNotificaciones;
import com.sagit.modulo.usuarios.dominio.Actor;
import com.sagit.modulo.usuarios.dominio.Rol;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/** Ayudante de la capa de aplicación para registrar auditoría (RNF05) y enviar notificaciones. */
public class Auditor {

    private final AuditoriaRepository auditoria;
    private final ServicioNotificaciones notificaciones;
    private final Clock reloj;

    public Auditor(AuditoriaRepository auditoria, ServicioNotificaciones notificaciones, Clock reloj) {
        this.auditoria = auditoria;
        this.notificaciones = notificaciones;
        this.reloj = reloj;
    }

    public LocalDateTime ahora() {
        return LocalDateTime.now(reloj).truncatedTo(ChronoUnit.MILLIS);
    }

    public void registrar(Actor actor, String accion, String codigo, String detalle) {
        auditoria.registrar(new EventoAuditoria(ahora(), actor.usuario(), accion, codigo, detalle));
    }

    public void notificarRol(Rol rol, String codigo, String mensaje) {
        notificaciones.notificar(new Notificacion(ahora(), rol, null, codigo, mensaje));
    }

    public void notificarUsuario(String usuario, String codigo, String mensaje) {
        notificaciones.notificar(new Notificacion(ahora(), null, usuario, codigo, mensaje));
    }
}
