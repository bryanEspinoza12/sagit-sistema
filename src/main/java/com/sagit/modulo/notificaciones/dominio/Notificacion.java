package com.sagit.modulo.notificaciones.dominio;

import com.sagit.modulo.usuarios.dominio.Rol;

import java.time.LocalDateTime;

/** Aviso a un rol o a un usuario concreto (servicio de notificaciones del diagrama de contexto). */
public record Notificacion(LocalDateTime fecha, Rol paraRol, String paraUsuario, String codigoIncidente, String mensaje) {

    public boolean esPara(Rol rol, String usuario) {
        return (paraRol != null && paraRol == rol) || (paraUsuario != null && paraUsuario.equals(usuario));
    }
}
