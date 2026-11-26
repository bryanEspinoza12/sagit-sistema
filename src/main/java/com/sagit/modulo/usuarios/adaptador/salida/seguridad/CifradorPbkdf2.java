package com.sagit.modulo.usuarios.adaptador.salida.seguridad;

import com.sagit.modulo.usuarios.puerto.salida.CifradorClaves;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Hash de contraseñas con PBKDF2-HMAC-SHA256 y sal aleatoria. Formato: pbkdf2$iteraciones$sal$hash. */
public class CifradorPbkdf2 implements CifradorClaves {

    private static final int ITERACIONES = 120_000;
    private static final int BITS = 256;
    private final SecureRandom aleatorio = new SecureRandom();

    @Override
    public String cifrar(String clave) {
        byte[] sal = new byte[16];
        aleatorio.nextBytes(sal);
        byte[] hash = derivar(clave.toCharArray(), sal, ITERACIONES);
        Base64.Encoder b64 = Base64.getEncoder();
        return "pbkdf2$" + ITERACIONES + "$" + b64.encodeToString(sal) + "$" + b64.encodeToString(hash);
    }

    @Override
    public boolean verificar(String clave, String almacenado) {
        try {
            String[] p = almacenado.split("\\$");
            if (p.length != 4 || !p[0].equals("pbkdf2")) {
                return false;
            }
            byte[] sal = Base64.getDecoder().decode(p[2]);
            byte[] esperado = Base64.getDecoder().decode(p[3]);
            byte[] calculado = derivar(clave.toCharArray(), sal, Integer.parseInt(p[1]));
            return MessageDigest.isEqual(esperado, calculado);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static byte[] derivar(char[] clave, byte[] sal, int iteraciones) {
        try {
            PBEKeySpec spec = new PBEKeySpec(clave, sal, iteraciones, BITS);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo calcular el hash de la contraseña", e);
        }
    }
}
