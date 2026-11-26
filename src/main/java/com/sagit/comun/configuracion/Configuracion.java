package com.sagit.comun.configuracion;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.util.Properties;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;

/**
 * Lee application.properties (del classpath, o el archivo indicado con -Dsagit.config=ruta).
 * Cualquier clave puede sobrescribirse con -Dclave=valor.
 */
public final class Configuracion {

    private final Properties p = new Properties();

    public Configuracion() {
        try (InputStream in = Configuracion.class.getResourceAsStream("/application.properties")) {
            if (in != null) {
                p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
            String externo = System.getProperty("sagit.config");
            if (externo != null) {
                try (InputStream ext = Files.newInputStream(Path.of(externo))) {
                    p.load(new InputStreamReader(ext, StandardCharsets.UTF_8));
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer la configuracion", e);
        }
    }

    public String texto(String clave, String defecto) {
        return System.getProperty(clave, p.getProperty(clave, defecto)).trim();
    }

    public int entero(String clave, int defecto) {
        return Integer.parseInt(texto(clave, String.valueOf(defecto)));
    }

    public double decimal(String clave, double defecto) {
        return Double.parseDouble(texto(clave, String.valueOf(defecto)));
    }

    public boolean booleano(String clave, boolean defecto) {
        return Boolean.parseBoolean(texto(clave, String.valueOf(defecto)));
    }

    /** Contexto TLS a partir del almacen PKCS12 configurado (classpath:... o ruta de archivo). */
    public SSLContext contextoSsl() {
        try {
            KeyStore ks = cargarAlmacen();
            char[] clave = texto("ssl.clave", "").toCharArray();
            KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            kmf.init(ks, clave);
            SSLContext ctx = SSLContext.getInstance("TLS");
            ctx.init(kmf.getKeyManagers(), null, null);
            return ctx;
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo configurar HTTPS: " + e.getMessage(), e);
        }
    }

    /** Contexto TLS de cliente que confia en el certificado del servidor (para la herramienta de medicion). */
    public SSLContext contextoSslCliente() {
        try {
            TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            tmf.init(cargarAlmacen());
            SSLContext ctx = SSLContext.getInstance("TLS");
            ctx.init(null, tmf.getTrustManagers(), null);
            return ctx;
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo configurar el cliente HTTPS: " + e.getMessage(), e);
        }
    }

    private KeyStore cargarAlmacen() throws Exception {
        String ruta = texto("ssl.almacen", "classpath:ssl/sagit-keystore.p12");
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (InputStream in = ruta.startsWith("classpath:")
                ? Configuracion.class.getResourceAsStream("/" + ruta.substring("classpath:".length()))
                : Files.newInputStream(Path.of(ruta))) {
            if (in == null) {
                throw new IllegalStateException("No se encontro el almacen " + ruta);
            }
            ks.load(in, texto("ssl.clave", "").toCharArray());
        }
        return ks;
    }
}
