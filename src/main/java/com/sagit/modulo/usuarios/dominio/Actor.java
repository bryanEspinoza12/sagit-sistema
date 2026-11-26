package com.sagit.modulo.usuarios.dominio;


/** Quién ejecuta una operación (usuario autenticado o sistema). Lo usan todas las reglas de autorización. */
public record Actor(String usuario, String nombre, Rol rol) {

    public static final Actor SISTEMA = new Actor("sistema", "Agentes SA-GIT", Rol.MONITOREO);

    public Actor {
        if (usuario == null || usuario.isBlank() || rol == null) {
            throw new IllegalArgumentException("El actor necesita usuario y rol");
        }
        if (nombre == null || nombre.isBlank()) {
            nombre = usuario;
        }
    }

    public void exigirPersonalTi() {
        if (!rol.esPersonalTi()) {
            throw new AccesoDenegadoException("Solo el personal de TI puede realizar esta operación");
        }
    }

    public void exigirAprobador() {
        if (!rol.puedeAprobar()) {
            throw new AccesoDenegadoException("Solo el Administrador de TI puede aprobar o rechazar acciones");
        }
    }

    public void exigirGestorUsuarios() {
        if (!rol.puedeGestionarUsuarios()) {
            throw new AccesoDenegadoException("Solo el Administrador de TI puede gestionar usuarios");
        }
    }
}
