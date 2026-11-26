package com.sagit.comun.adaptador.entrada.rest;

import com.sagit.comun.configuracion.Configuracion;
import com.sagit.comun.configuracion.Contenedor;
import com.sagit.comun.configuracion.DatosIniciales;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** API REST de extremo a extremo sobre HTTPS (RNF01, RNF08). */
class ApiRestIntegracionTest {

    private ServidorApiHttps servidor;
    private HttpClient cliente;
    private String base;

    @BeforeEach
    void iniciar() throws Exception {
        System.setProperty("repositorio.tipo", "memoria");
        System.setProperty("datos.demo", "false");
        System.setProperty("simulacion.retardo.ms", "0");
        System.setProperty("simulacion.exito", "1.0");
        System.setProperty("simulacion.recuperacion", "1.0");
        Configuracion cfg = new Configuracion();
        Contenedor c = new Contenedor(cfg, true);
        DatosIniciales.cargar(c);
        ApiController api = new ApiController(c.autenticacion, c.registro, c.consulta, c.aprobacion, c.chatbot,
                new TokenJwt(cfg.texto("jwt.secreto", ""), c.reloj), 3600);
        servidor = new ServidorApiHttps(0, cfg.contextoSsl(), 4, api, c.incidentes::disponible);
        servidor.iniciar();
        base = "https://localhost:" + servidor.puerto() + "/api";
        cliente = HttpClient.newBuilder().sslContext(cfg.contextoSslCliente()).build();
    }

    @AfterEach
    void detener() {
        servidor.detener();
    }

    private HttpResponse<String> post(String ruta, String token, String json) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + ruta)).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json));
        if (token != null) b.header("Authorization", "Bearer " + token);
        return cliente.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String ruta, String token) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + ruta));
        if (token != null) b.header("Authorization", "Bearer " + token);
        return cliente.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String login(String usuario, String clave) throws Exception {
        HttpResponse<String> r = post("/auth/login", null, "{\"usuario\":\"" + usuario + "\",\"clave\":\"" + clave + "\"}");
        assertEquals(200, r.statusCode());
        Matcher m = Pattern.compile("\"token\":\"([^\"]+)\"").matcher(r.body());
        assertTrue(m.find());
        return m.group(1);
    }

    private static final String ALERTA = "{\"fuente\":\"Prometheus\",\"servicioAfectado\":\"API-Gateway\","
            + "\"descripcion\":\"El API Gateway no responde (caída)\"}";

    @Test
    void loginIncorrectoResponde401() throws Exception {
        assertEquals(401, post("/auth/login", null, "{\"usuario\":\"admin\",\"clave\":\"mala\"}").statusCode());
    }

    @Test
    void alertaConTokenResponde201YDuplicada409() throws Exception {
        String t = login("monitoreo", "Monitoreo123*");
        HttpResponse<String> r = post("/incidentes", t, ALERTA);
        assertEquals(201, r.statusCode());
        assertTrue(r.body().contains("\"codigo\":\"INC-000001\""));
        assertEquals(409, post("/incidentes", t, ALERTA).statusCode());
    }

    @Test
    void sinTokenResponde401YUsuarioFinal403() throws Exception {
        assertEquals(401, post("/incidentes", null, ALERTA).statusCode());
        assertEquals(403, post("/incidentes", login("usuario", "Usuario123*"), ALERTA).statusCode());
    }

    @Test
    void datosInvalidosResponde400() throws Exception {
        String t = login("monitoreo", "Monitoreo123*");
        HttpResponse<String> r = post("/incidentes", t, "{\"fuente\":\"\",\"servicioAfectado\":\"X\",\"descripcion\":\"Y\"}");
        assertEquals(400, r.statusCode());
        assertTrue(r.body().contains("\"campo\":\"fuente\""));
    }

    @Test
    void administradorApruebaPorApi() throws Exception {
        post("/incidentes", login("monitoreo", "Monitoreo123*"), ALERTA);
        String admin = login("admin", "Admin123*");
        HttpResponse<String> detalle = get("/incidentes/INC-000001", admin);
        assertEquals(200, detalle.statusCode());
        assertTrue(detalle.body().contains("PENDIENTE_APROBACION"));
        assertEquals(200, post("/incidentes/INC-000001/aprobacion", admin, "{\"aprobar\":true,\"comentario\":\"ok\"}").statusCode());
        assertTrue(get("/incidentes/INC-000001", admin).body().contains("\"estado\":\"RESUELTO\""));
        assertEquals(404, get("/incidentes/INC-999999", admin).statusCode());
    }

    @Test
    void chatbotMetricasYSalud() throws Exception {
        String u = login("usuario", "Usuario123*");
        HttpResponse<String> chat = post("/chatbot", u, "{\"mensaje\":\"ayuda\"}");
        assertEquals(200, chat.statusCode());
        assertTrue(chat.body().contains("respuesta"));
        assertEquals(403, get("/metricas", u).statusCode());
        assertEquals(200, get("/metricas", login("soporte", "Soporte123*")).statusCode());
        assertEquals(200, get("/salud", null).statusCode());
    }
}
