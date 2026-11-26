package com.sagit.modulo.usuarios.puerto.entrada;

import com.sagit.modulo.usuarios.dominio.Actor;
import com.sagit.modulo.usuarios.dominio.Rol;
import com.sagit.modulo.usuarios.dominio.Usuario;

import java.util.List;

/** Administración de cuentas (solo Administrador de TI). */
public interface GestionUsuariosUseCase {

    List<Usuario> listar(Actor actor);

    Usuario crear(Actor actor, String usuario, String nombre, Rol rol, String clave);

    void cambiarEstado(Actor actor, String usuario, boolean activo);
}
