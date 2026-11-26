package com.sagit.comun.adaptador.entrada.rest;

import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;
import javax.net.ssl.SSLContext;

/** Servidor REST sobre HTTPS/TLS (RNF01) con pool de hilos (RNF02) y health check (RNF03). */
public class ServidorApiHttps {

    private final HttpsServer servidor;
    private final ExecutorService hilos;

    public ServidorApiHttps(int puerto, SSLContext ssl, int hilosAtencion, ApiController api,
                            BooleanSupplier almacenamientoDisponible) throws IOException {
        servidor = HttpsServer.create(new InetSocketAddress(puerto), 100);
        servidor.setHttpsConfigurator(new HttpsConfigurator(ssl));
        servidor.createContext("/api/salud", salud(almacenamientoDisponible));
        servidor.createContext("/api", api);
        hilos = Executors.newFixedThreadPool(hilosAtencion);
        servidor.setExecutor(hilos);
    }

    private static HttpHandler salud(BooleanSupplier disponible) {
        return ex -> {
            try {
                boolean ok;
                try {
                    ok = disponible.getAsBoolean();
                } catch (RuntimeException e) {
                    ok = false;
                }
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("estado", ok ? "UP" : "DOWN");
                m.put("repositorio", ok ? "UP" : "DOWN");
                ApiController.responder(ex, ok ? 200 : 503, m);
            } finally {
                ex.close();
            }
        };
    }

    public void iniciar() {
        servidor.start();
    }

    public int puerto() {
        return servidor.getAddress().getPort();
    }

    public void detener() {
        servidor.stop(0);
        hilos.shutdownNow();
    }
}
