package com.sagit.modulo.usuarios.dominio;

import com.sagit.comun.dominio.DatosInvalidosException;


/** Cuenta de usuario. La clave nunca se guarda en texto plano: solo su hash (RNF01). */
public record Usuario(String usuario, String nombre, Rol rol, String hashClave, boolean activo,
                      int intentosFallidos) {

    public static final int MAX_INTENTOS = 5;

    public Usuario {
        if (usuario == null || !usuario.strip().matches("[A-Za-z0-9._-]{3,30}")) {
            throw new DatosInvalidosException("usuario", "El usuario debe tener de 3 a 30 letras, números, punto, guion o guion bajo");
        }
        usuario = usuario.strip().toLowerCase();
        if (nombre == null || nombre.isBlank()) {
            throw new DatosInvalidosException("nombre", "El nombre es obligatorio");
        }
        nombre = nombre.strip();
        if (rol == null) {
            throw new DatosInvalidosException("rol", "El rol es obligatorio");
        }
        if (hashClave == null || hashClave.isBlank()) {
            throw new DatosInvalidosException("clave", "La clave es obligatoria");
        }
    }

    public boolean bloqueado() {
        return intentosFallidos >= MAX_INTENTOS;
    }

    public Usuario conIntentoFallido() {
        return new Usuario(usuario, nombre, rol, hashClave, activo, intentosFallidos + 1);
    }

    public Usuario conIntentosReiniciados() {
        return new Usuario(usuario, nombre, rol, hashClave, activo, 0);
    }

    public Usuario conEstado(boolean nuevoActivo) {
        return new Usuario(usuario, nombre, rol, hashClave, nuevoActivo, nuevoActivo ? 0 : intentosFallidos);
    }

    public Actor comoActor() {
        return new Actor(usuario, nombre, rol);
    }

    /** Política de contraseñas: mínimo 8 caracteres con mayúscula, minúscula y número. */
    public static void validarClave(String clave) {
        if (clave == null || clave.length() < 8 || !clave.matches(".*[A-Z].*")
                || !clave.matches(".*[a-z].*") || !clave.matches(".*\\d.*")) {
            throw new DatosInvalidosException("clave",
                    "La clave debe tener al menos 8 caracteres, una mayúscula, una minúscula y un número");
        }
    }
}
