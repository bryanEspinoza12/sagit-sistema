package com.sagit.modulo.usuarios.aplicacion;

import com.sagit.modulo.auditoria.aplicacion.Auditor;
import com.sagit.modulo.usuarios.dominio.Actor;
import com.sagit.modulo.usuarios.dominio.CredencialesInvalidasException;
import com.sagit.modulo.usuarios.dominio.Rol;
import com.sagit.modulo.usuarios.dominio.Usuario;
import com.sagit.modulo.usuarios.puerto.entrada.AutenticacionUseCase;
import com.sagit.modulo.usuarios.puerto.salida.CifradorClaves;
import com.sagit.modulo.usuarios.puerto.salida.UsuarioRepository;


/** RNF01: inicio de sesión con bloqueo tras 5 intentos fallidos y auditoría de accesos. */
public class AutenticacionService implements AutenticacionUseCase {

    private final UsuarioRepository usuarios;
    private final CifradorClaves cifrador;
    private final Auditor auditor;

    public AutenticacionService(UsuarioRepository usuarios, CifradorClaves cifrador, Auditor auditor) {
        this.usuarios = usuarios;
        this.cifrador = cifrador;
        this.auditor = auditor;
    }

    @Override
    public Actor iniciarSesion(String nombreUsuario, String clave) {
        String clave2 = clave == null ? "" : clave;
        String login = nombreUsuario == null ? "" : nombreUsuario.strip().toLowerCase();
        Usuario u = usuarios.buscar(login).orElse(null);
        Actor registro = new Actor(login.isBlank() ? "desconocido" : login, null, com.sagit.modulo.usuarios.dominio.Rol.USUARIO_FINAL);
        if (u == null) {
            auditor.registrar(registro, "LOGIN_FALLIDO", "", "Usuario inexistente");
            throw new CredencialesInvalidasException("Usuario o contraseña incorrectos");
        }
        if (!u.activo()) {
            auditor.registrar(u.comoActor(), "LOGIN_FALLIDO", "", "Cuenta desactivada");
            throw new CredencialesInvalidasException("La cuenta está desactivada. Contacte al Administrador de TI");
        }
        if (u.bloqueado()) {
            auditor.registrar(u.comoActor(), "LOGIN_FALLIDO", "", "Cuenta bloqueada");
            throw new CredencialesInvalidasException("Cuenta bloqueada por " + Usuario.MAX_INTENTOS
                    + " intentos fallidos. Contacte al Administrador de TI");
        }
        if (!cifrador.verificar(clave2, u.hashClave())) {
            Usuario actualizado = u.conIntentoFallido();
            usuarios.guardar(actualizado);
            auditor.registrar(u.comoActor(), "LOGIN_FALLIDO", "", "Contraseña incorrecta (" + actualizado.intentosFallidos() + ")");
            int restantes = Usuario.MAX_INTENTOS - actualizado.intentosFallidos();
            throw new CredencialesInvalidasException(restantes > 0
                    ? "Usuario o contraseña incorrectos. Intentos restantes: " + restantes
                    : "Cuenta bloqueada por intentos fallidos. Contacte al Administrador de TI");
        }
        if (u.intentosFallidos() > 0) {
            usuarios.guardar(u.conIntentosReiniciados());
        }
        auditor.registrar(u.comoActor(), "LOGIN", "", "Inicio de sesión como " + u.rol().nombre());
        return u.comoActor();
    }

    @Override
    public void cerrarSesion(Actor actor) {
        auditor.registrar(actor, "LOGOUT", "", "Cierre de sesión");
    }

    @Override
    public void cambiarClave(Actor actor, String claveActual, String claveNueva) {
        Usuario u = usuarios.buscar(actor.usuario())
                .orElseThrow(() -> new CredencialesInvalidasException("Usuario no encontrado"));
        if (!cifrador.verificar(claveActual == null ? "" : claveActual, u.hashClave())) {
            throw new CredencialesInvalidasException("La contraseña actual no es correcta");
        }
        Usuario.validarClave(claveNueva);
        usuarios.guardar(new Usuario(u.usuario(), u.nombre(), u.rol(), cifrador.cifrar(claveNueva), u.activo(), 0));
        auditor.registrar(actor, "CAMBIO_CLAVE", "", "Contraseña actualizada");
    }
}
