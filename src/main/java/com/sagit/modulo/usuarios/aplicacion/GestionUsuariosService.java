package com.sagit.modulo.usuarios.aplicacion;

import com.sagit.comun.dominio.DatosInvalidosException;
import com.sagit.comun.dominio.RecursoNoEncontradoException;
import com.sagit.modulo.auditoria.aplicacion.Auditor;
import com.sagit.modulo.usuarios.dominio.Actor;
import com.sagit.modulo.usuarios.dominio.Rol;
import com.sagit.modulo.usuarios.dominio.Usuario;
import com.sagit.modulo.usuarios.puerto.entrada.GestionUsuariosUseCase;
import com.sagit.modulo.usuarios.puerto.salida.CifradorClaves;
import com.sagit.modulo.usuarios.puerto.salida.UsuarioRepository;

import java.util.Comparator;
import java.util.List;

/** Administración de cuentas por el Administrador de TI. */
public class GestionUsuariosService implements GestionUsuariosUseCase {

    private final UsuarioRepository usuarios;
    private final CifradorClaves cifrador;
    private final Auditor auditor;

    public GestionUsuariosService(UsuarioRepository usuarios, CifradorClaves cifrador, Auditor auditor) {
        this.usuarios = usuarios;
        this.cifrador = cifrador;
        this.auditor = auditor;
    }

    @Override
    public List<Usuario> listar(Actor actor) {
        actor.exigirGestorUsuarios();
        return usuarios.listar().stream().sorted(Comparator.comparing(Usuario::usuario)).toList();
    }

    @Override
    public Usuario crear(Actor actor, String usuario, String nombre, Rol rol, String clave) {
        actor.exigirGestorUsuarios();
        Usuario.validarClave(clave);
        Usuario nuevo = new Usuario(usuario, nombre, rol, cifrador.cifrar(clave), true, 0);
        if (usuarios.buscar(nuevo.usuario()).isPresent()) {
            throw new DatosInvalidosException("usuario", "Ya existe el usuario " + nuevo.usuario());
        }
        usuarios.guardar(nuevo);
        auditor.registrar(actor, "USUARIO_CREADO", "", nuevo.usuario() + " (" + rol.nombre() + ")");
        return nuevo;
    }

    @Override
    public void cambiarEstado(Actor actor, String usuario, boolean activo) {
        actor.exigirGestorUsuarios();
        if (actor.usuario().equalsIgnoreCase(usuario) && !activo) {
            throw new DatosInvalidosException("usuario", "No puede desactivar su propia cuenta");
        }
        Usuario u = usuarios.buscar(usuario.toLowerCase())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario " + usuario));
        usuarios.guardar(u.conEstado(activo));
        auditor.registrar(actor, activo ? "USUARIO_ACTIVADO" : "USUARIO_DESACTIVADO", "", u.usuario());
    }
}
