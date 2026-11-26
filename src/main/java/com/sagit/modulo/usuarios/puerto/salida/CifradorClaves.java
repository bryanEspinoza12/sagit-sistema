package com.sagit.modulo.usuarios.puerto.salida;

/** Hash seguro de contraseñas (RNF01). */
public interface CifradorClaves {

    String cifrar(String clave);

    boolean verificar(String clave, String hash);
}
