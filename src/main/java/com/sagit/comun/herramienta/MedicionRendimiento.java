package com.sagit.comun.herramienta;

import com.sagit.comun.configuracion.Configuracion;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Verificación cuantitativa de los requisitos no funcionales contra la API en ejecución.
 * Ejecutar con la aplicación iniciada: en NetBeans, clic derecho sobre este archivo > Run File.
 */
public final class MedicionRendimiento {

    private MedicionRendimiento() {
    }

    public static void main(String[] args) throws Exception {
        Configuracion cfg = new Configuracion();
        String base = "https://localhost:" + cfg.entero("servidor.puerto", 8443) + "/api";
        HttpClient cliente = HttpClient.newBuilder().sslContext(cfg.contextoSslCliente())
                .connectTimeout(Duration.ofSeconds(5)).build();
        String prefijo = "Medicion-" + System.currentTimeMillis();

        System.out.println("=== 0) Inicio de sesión de la cuenta de monitoreo (RNF01) ===");
        Resp login = post(cliente, base + "/auth/login", null, "{\"usuario\":\"monitoreo\",\"clave\":\"Monitoreo123*\"}");
        Matcher m = Pattern.compile("\"token\":\"([^\"]+)\"").matcher(login.cuerpo);
        if (login.codigo != 200 || !m.find()) {
            System.out.println("No se pudo iniciar sesión (HTTP " + login.codigo + "): " + login.cuerpo);
            System.out.println("¿Está la aplicación en ejecución (F6)?");
            return;
        }
        String token = m.group(1);
        System.out.println("Login HTTP 200 -> token JWT recibido");

        System.out.println();
        System.out.println("=== 1) Diez registros seguidos (RF01, RNF02) ===");
        List<Double> tiempos = new ArrayList<>();
        int exitos = 0;
        for (int i = 1; i <= 10; i++) {
            Resp r = alerta(cliente, base, token, prefijo + "-Servicio-" + i);
            tiempos.add(r.segundos);
            if (r.codigo == 201) exitos++;
            System.out.printf(Locale.US, "%2d. %.3f s  -> HTTP %d%n", i, r.segundos, r.codigo);
        }
        double prom = tiempos.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double max = tiempos.stream().mapToDouble(Double::doubleValue).max().orElse(0);

        System.out.println();
        System.out.println("=== 2) Seguridad (RNF01) ===");
        int sinToken = alerta(cliente, base, null, prefijo + "-SinToken").codigo;
        Resp malaClave = post(cliente, base + "/auth/login", null, "{\"usuario\":\"cuenta.inexistente\",\"clave\":\"incorrecta\"}");
        System.out.println("Canal HTTPS: Si | Alerta sin token -> HTTP " + sinToken + " | Login con clave incorrecta -> HTTP " + malaClave.codigo);

        System.out.println();
        System.out.println("=== 3) Disponibilidad (RNF03) ===");
        Resp salud = get(cliente, base + "/salud", null);
        System.out.println("GET /api/salud -> HTTP " + salud.codigo + " " + salud.cuerpo);

        System.out.println();
        System.out.println("=== 4) Chatbot (RF08: respuesta < 3 s) ===");
        Resp chat = post(cliente, base + "/chatbot", token, "{\"mensaje\":\"ayuda\"}");
        System.out.printf(Locale.US, "POST /api/chatbot -> HTTP %d en %.3f s%n", chat.codigo, chat.segundos);

        System.out.println();
        System.out.println("=== 5) Escenario ATAM: 50 alertas simultáneas ===");
        ExecutorService pool = Executors.newFixedThreadPool(50);
        List<Callable<Resp>> tareas = new ArrayList<>();
        for (int i = 1; i <= 50; i++) {
            String servicio = prefijo + "-Carga-" + i;
            tareas.add(() -> alerta(cliente, base, token, servicio));
        }
        double suma = 0, maxC = 0;
        int okC = 0;
        for (Future<Resp> f : pool.invokeAll(tareas)) {
            Resp r = f.get();
            suma += r.segundos;
            maxC = Math.max(maxC, r.segundos);
            if (r.codigo == 201) okC++;
        }
        pool.shutdown();

        System.out.println();
        System.out.println("=== Tabla de indicadores ===");
        String fmt = "%-36s %-9s %-34s %s%n";
        System.out.printf(Locale.US, fmt, "Indicador", "Umbral", "Medido", "Cumple");
        System.out.printf(Locale.US, fmt, "Tiempo de respuesta (10 registros)", "<= 2 s",
                String.format(Locale.US, "%.3f s (max %.3f s)", prom, max), prom <= 2 ? "Si" : "No");
        boolean seguro = sinToken == 401 && malaClave.codigo == 401;
        System.out.printf(Locale.US, fmt, "Seguridad (HTTPS + autenticación)", "Si",
                "HTTPS; sin token=" + sinToken + "; clave mala=" + malaClave.codigo, seguro ? "Si" : "No");
        double disp = exitos * 10.0;
        System.out.printf(Locale.US, fmt, "Disponibilidad (exitos / 10)", ">= 99 %",
                String.format(Locale.US, "%.0f %% (%d de 10), salud=%d", disp, exitos, salud.codigo),
                disp >= 99 && salud.codigo == 200 ? "Si" : "No");
        System.out.printf(Locale.US, fmt, "Chatbot (RF08)", "< 3 s",
                String.format(Locale.US, "%.3f s", chat.segundos), chat.codigo == 200 && chat.segundos < 3 ? "Si" : "No");
        System.out.printf(Locale.US, fmt, "Carga 50 simultáneos (promedio)", "<= 2 s",
                String.format(Locale.US, "%.3f s (max %.3f s, %d/50)", suma / 50, maxC, okC), suma / 50 <= 2 ? "Si" : "No");
    }

    private record Resp(int codigo, String cuerpo, double segundos) {
    }

    private static Resp alerta(HttpClient c, String base, String token, String servicio) {
        return post(c, base + "/incidentes", token, "{\"fuente\":\"Prometheus-AlertManager\",\"servicioAfectado\":\""
                + servicio + "\",\"descripcion\":\"High Memory Usage Alert (> 95%) - prueba de medición\"}");
    }

    private static Resp post(HttpClient c, String url, String token, String json) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(json));
        return enviar(c, b, token);
    }

    private static Resp get(HttpClient c, String url, String token) {
        return enviar(c, HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10)).GET(), token);
    }

    private static Resp enviar(HttpClient c, HttpRequest.Builder b, String token) {
        if (token != null) b.header("Authorization", "Bearer " + token);
        long t0 = System.nanoTime();
        try {
            HttpResponse<String> r = c.send(b.build(), HttpResponse.BodyHandlers.ofString());
            return new Resp(r.statusCode(), r.body(), (System.nanoTime() - t0) / 1e9);
        } catch (Exception e) {
            System.out.println("   error de conexión: " + e.getMessage());
            return new Resp(-1, "", (System.nanoTime() - t0) / 1e9);
        }
    }
}
