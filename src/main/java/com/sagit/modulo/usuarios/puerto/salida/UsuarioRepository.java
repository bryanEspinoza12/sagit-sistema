package com.sagit.modulo.usuarios.puerto.salida;

import com.sagit.modulo.usuarios.dominio.Usuario;

import java.util.List;
import java.util.Optional;

/** Persistencia de cuentas de usuario. */
public interface UsuarioRepository {

    Optional<Usuario> buscar(String usuario);

    void guardar(Usuario usuario);

    List<Usuario> listar();
}
