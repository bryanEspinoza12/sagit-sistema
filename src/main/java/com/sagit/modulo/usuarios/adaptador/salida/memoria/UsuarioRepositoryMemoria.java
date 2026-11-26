package com.sagit.modulo.usuarios.adaptador.salida.memoria;

import com.sagit.modulo.usuarios.dominio.Usuario;
import com.sagit.modulo.usuarios.puerto.salida.UsuarioRepository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Cuentas de usuario en memoria. */
public class UsuarioRepositoryMemoria implements UsuarioRepository {

    private final Map<String, Usuario> usuarios = new ConcurrentHashMap<>();

    @Override
    public Optional<Usuario> buscar(String usuario) {
        return Optional.ofNullable(usuarios.get(usuario == null ? "" : usuario.toLowerCase()));
    }

    @Override
    public void guardar(Usuario usuario) {
        usuarios.put(usuario.usuario(), usuario);
    }

    @Override
    public List<Usuario> listar() {
        return List.copyOf(usuarios.values());
    }
}
