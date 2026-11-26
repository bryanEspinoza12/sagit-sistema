package com.sagit.comun.adaptador.entrada.rest;

import com.sagit.modulo.usuarios.dominio.Usuario;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Emision y verificacion de tokens JWT firmados con HS256 (RNF01: autenticacion por rol).
 * Implementado con javax.crypto para no depender de librerias externas.
 */
public class TokenJwt {

    
    public record Usuario(String sujeto, String rol) {
    }

    public static class TokenInvalidoException extends RuntimeException {
        public TokenInvalidoException(String mensaje) {
            super(mensaje);
        }
    }

    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64D = Base64.getUrlDecoder();

    private final byte[] secreto;
    private final Clock reloj;

    public TokenJwt(String secreto, Clock reloj) {
        if (secreto == null || secreto.length() < 32) {
            throw new IllegalArgumentException("jwt.secreto debe tener al menos 32 caracteres");
        }
        this.secreto = secreto.getBytes(StandardCharsets.UTF_8);
        this.reloj = reloj;
    }

    public String emitir(String sujeto, String rol, long segundosVigencia) {
        String cabecera = B64.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("sub", sujeto);
        datos.put("rol", rol);
        datos.put("exp", reloj.instant().getEpochSecond() + segundosVigencia);
        String cuerpo = B64.encodeToString(Json.escribirObjeto(datos).getBytes(StandardCharsets.UTF_8));
        String firmado = cabecera + "." + cuerpo;
        return firmado + "." + B64.encodeToString(firmar(firmado));
    }

    public Usuario verificar(String token) {
        if (token == null || token.isBlank()) {
            throw new TokenInvalidoException("Falta el token");
        }
        String[] partes = token.split("\\.");
        if (partes.length != 3) {
            throw new TokenInvalidoException("Formato de token no valido");
        }
        byte[] esperado = firmar(partes[0] + "." + partes[1]);
        byte[] recibido;
        Map<String, String> cabecera;
        Map<String, String> datos;
        try {
            recibido = B64D.decode(partes[2]);
            cabecera = Json.leerObjeto(new String(B64D.decode(partes[0]), StandardCharsets.UTF_8));
            datos = Json.leerObjeto(new String(B64D.decode(partes[1]), StandardCharsets.UTF_8));
        } catch (IllegalArgumentException e) {
            throw new TokenInvalidoException("Token mal codificado");
        }
        if (!"HS256".equals(cabecera.get("alg"))) {
            throw new TokenInvalidoException("Algoritmo no permitido");
        }
        if (!MessageDigest.isEqual(esperado, recibido)) {
            throw new TokenInvalidoException("Firma no valida");
        }
        long exp;
        try {
            exp = Long.parseLong(datos.get("exp"));
        } catch (NumberFormatException | NullPointerException e) {
            throw new TokenInvalidoException("Token sin fecha de expiracion");
        }
        if (reloj.instant().getEpochSecond() >= exp) {
            throw new TokenInvalidoException("Token expirado");
        }
        String sujeto = datos.get("sub");
        String rol = datos.get("rol");
        if (sujeto == null || sujeto.isBlank() || rol == null) {
            throw new TokenInvalidoException("Token sin sujeto o rol");
        }
        return new Usuario(sujeto, rol);
    }

    private byte[] firmar(String datos) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secreto, "HmacSHA256"));
            return mac.doFinal(datos.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo firmar el token", e);
        }
    }
}
