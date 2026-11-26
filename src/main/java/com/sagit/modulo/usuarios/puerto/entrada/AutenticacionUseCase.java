package com.sagit.modulo.usuarios.puerto.entrada;

import com.sagit.modulo.usuarios.dominio.CredencialesInvalidasException;
import com.sagit.modulo.usuarios.dominio.Actor;


/** Inicio de sesión con usuario y contraseña (RNF01). */
public interface AutenticacionUseCase {

    /** Devuelve el actor autenticado o lanza CredencialesInvalidasException. */
    Actor iniciarSesion(String usuario, String clave);

    void cerrarSesion(Actor actor);

    void cambiarClave(Actor actor, String claveActual, String claveNueva);
}
