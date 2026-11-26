package com.sagit.comun.adaptador.entrada.rest;

import com.sagit.modulo.reportes.dominio.CalculadoraMetricas.ResumenMetricas;
import com.sagit.modulo.incidentes.puerto.entrada.ConsultaIncidentesUseCase.Filtro;
import com.sagit.modulo.incidentes.puerto.entrada.RegistrarIncidenteUseCase.ComandoAutomatico;

import com.sagit.comun.dominio.DatosInvalidosException;
import com.sagit.comun.dominio.RecursoNoEncontradoException;
import com.sagit.comun.puerto.salida.RepositorioNoDisponibleException;
import com.sagit.modulo.incidentes.dominio.EstadoIncidente;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.incidentes.dominio.IncidenteDuplicadoException;
import com.sagit.modulo.incidentes.dominio.Severidad;
import com.sagit.modulo.incidentes.dominio.TransicionInvalidaException;
import com.sagit.modulo.incidentes.puerto.entrada.AprobacionUseCase;
import com.sagit.modulo.incidentes.puerto.entrada.ChatbotUseCase;
import com.sagit.modulo.incidentes.puerto.entrada.ConsultaIncidentesUseCase;
import com.sagit.modulo.incidentes.puerto.entrada.RegistrarIncidenteUseCase;
import com.sagit.modulo.usuarios.dominio.AccesoDenegadoException;
import com.sagit.modulo.usuarios.dominio.Actor;
import com.sagit.modulo.usuarios.dominio.CredencialesInvalidasException;
import com.sagit.modulo.usuarios.dominio.Rol;
import com.sagit.modulo.usuarios.dominio.Usuario;
import com.sagit.modulo.usuarios.puerto.entrada.AutenticacionUseCase;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Adaptador de entrada REST (RNF08, interoperabilidad). Traduce HTTP+JSON a los puertos de entrada
 * y las excepciones del dominio a códigos HTTP. No contiene reglas del negocio.
 *
 * POST /api/auth/login                      {"usuario","clave"} -> token JWT
 * POST /api/incidentes                      alerta de monitoreo {"fuente","servicioAfectado","descripcion"}
 * GET  /api/incidentes?estado=&severidad=   listado (personal TI: todos; usuario final: los suyos)
 * GET  /api/incidentes/{codigo}             detalle e historial
 * POST /api/incidentes/{codigo}/aprobacion  {"aprobar":true|false,"comentario"} (Administrador TI)
 * POST /api/chatbot                         {"mensaje"}
 * GET  /api/metricas                        MTTR y totales (personal TI)
 */
public class ApiController implements HttpHandler {

    private static final Logger LOG = Logger.getLogger(ApiController.class.getName());
    private static final int MAX_CUERPO = 64 * 1024;

    private final AutenticacionUseCase autenticacion;
    private final RegistrarIncidenteUseCase registro;
    private final ConsultaIncidentesUseCase consulta;
    private final AprobacionUseCase aprobacion;
    private final ChatbotUseCase chatbot;
    private final TokenJwt tokens;
    private final long segundosToken;

    public ApiController(AutenticacionUseCase autenticacion, RegistrarIncidenteUseCase registro,
                         ConsultaIncidentesUseCase consulta, AprobacionUseCase aprobacion, ChatbotUseCase chatbot,
                         TokenJwt tokens, long segundosToken) {
        this.autenticacion = autenticacion;
        this.registro = registro;
        this.consulta = consulta;
        this.aprobacion = aprobacion;
        this.chatbot = chatbot;
        this.tokens = tokens;
        this.segundosToken = segundosToken;
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        try {
            String metodo = ex.getRequestMethod().toUpperCase();
            String ruta = ex.getRequestURI().getPath().replaceAll("/+$", "");
            String[] partes = ruta.split("/");   // "", "api", recurso, ...

            if (ruta.equals("/api/auth/login") && metodo.equals("POST")) {
                Map<String, String> b = cuerpo(ex);
                Actor a = autenticacion.iniciarSesion(b.get("usuario"), b.get("clave"));
                Map<String, Object> r = new LinkedHashMap<>();
                r.put("token", tokens.emitir(a.usuario(), a.rol().name(), segundosToken));
                r.put("usuario", a.usuario());
                r.put("rol", a.rol().name());
                r.put("expiraEnSegundos", segundosToken);
                responder(ex, 200, r);
                return;
            }

            Actor actor = autenticar(ex);

            if (ruta.equals("/api/incidentes") && metodo.equals("POST")) {
                Map<String, String> b = cuerpo(ex);
                Incidente i = registro.registrarAutomatico(actor,
                        new ComandoAutomatico(b.get("fuente"), b.get("servicioAfectado"), b.get("descripcion")));
                ex.getResponseHeaders().set("Location", "/api/incidentes/" + i.codigo());
                responder(ex, 201, aMapa(i));
            } else if (ruta.equals("/api/incidentes") && metodo.equals("GET")) {
                Map<String, String> q = query(ex);
                Filtro f = new Filtro(enumOrNull(EstadoIncidente.class, q.get("estado")),
                        enumOrNull(Severidad.class, q.get("severidad")), q.get("texto"));
                responder(ex, 200, consulta.listar(actor, f).stream().map(ApiController::aMapa).toList());
            } else if (partes.length == 4 && partes[2].equals("incidentes") && metodo.equals("GET")) {
                Incidente i = consulta.buscar(actor, partes[3]);
                Map<String, Object> r = aMapa(i);
                r.put("historial", consulta.historial(actor, i.codigo()).stream().map(e -> Map.of(
                        "fecha", e.fecha().toString(), "usuario", e.usuario(), "accion", e.accion(),
                        "detalle", e.detalle())).toList());
                responder(ex, 200, r);
            } else if (partes.length == 5 && partes[2].equals("incidentes") && partes[4].equals("aprobacion")
                    && metodo.equals("POST")) {
                Map<String, String> b = cuerpo(ex);
                boolean aprobar = Boolean.parseBoolean(b.getOrDefault("aprobar", "false"));
                Incidente i = aprobar ? aprobacion.aprobar(actor, partes[3], b.get("comentario"))
                        : aprobacion.rechazar(actor, partes[3], b.get("comentario"));
                responder(ex, 200, aMapa(i));
            } else if (ruta.equals("/api/chatbot") && metodo.equals("POST")) {
                ChatbotUseCase.Respuesta r = chatbot.responder(actor, cuerpo(ex).get("mensaje"));
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("respuesta", r.texto());
                m.put("codigoIncidente", r.codigoIncidente());
                responder(ex, 200, m);
            } else if (ruta.equals("/api/metricas") && metodo.equals("GET")) {
                ResumenMetricas m = consulta.metricas(actor);
                Map<String, Object> r = new LinkedHashMap<>();
                r.put("total", m.total());
                r.put("resueltos", m.resueltos());
                r.put("pendientesAprobacion", m.pendientesAprobacion());
                r.put("escalados", m.escalados());
                r.put("mttrMinutos", Math.round(m.mttrMinutos() * 100) / 100.0);
                r.put("porcentajeResolucionAutomatica", Math.round(m.porcentajeResolucionAutomatica()));
                r.put("porEstado", m.porEstado());
                r.put("porSeveridad", m.porSeveridad());
                responder(ex, 200, r);
            } else {
                responder(ex, 404, Map.of("error", "Ruta no encontrada: " + metodo + " " + ruta));
            }
        } catch (DatosInvalidosException | IllegalArgumentException e) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("error", e.getMessage());
            if (e instanceof DatosInvalidosException d) r.put("campo", d.getCampo());
            responder(ex, 400, r);
        } catch (TokenJwt.TokenInvalidoException | CredencialesInvalidasException e) {
            ex.getResponseHeaders().set("WWW-Authenticate", "Bearer");
            responder(ex, 401, Map.of("error", e.getMessage()));
        } catch (AccesoDenegadoException e) {
            responder(ex, 403, Map.of("error", e.getMessage()));
        } catch (RecursoNoEncontradoException e) {
            responder(ex, 404, Map.of("error", e.getMessage()));
        } catch (IncidenteDuplicadoException | TransicionInvalidaException e) {
            responder(ex, 409, Map.of("error", e.getMessage()));
        } catch (RepositorioNoDisponibleException e) {
            LOG.log(Level.WARNING, "Repositorio no disponible", e);
            ex.getResponseHeaders().set("Retry-After", "5");
            responder(ex, 503, Map.of("error", "Almacenamiento no disponible, reintente"));
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Error inesperado", e);
            responder(ex, 500, Map.of("error", "Error interno"));
        } finally {
            ex.close();
        }
    }

    private Actor autenticar(HttpExchange ex) {
        String auth = ex.getRequestHeaders().getFirst("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw new TokenJwt.TokenInvalidoException("Falta la cabecera Authorization: Bearer <token>");
        }
        TokenJwt.Usuario u = tokens.verificar(auth.substring(7).trim());
        Rol rol;
        try {
            rol = Rol.valueOf(u.rol());
        } catch (IllegalArgumentException e) {
            throw new TokenJwt.TokenInvalidoException("Rol desconocido en el token");
        }
        return new Actor(u.sujeto(), u.sujeto(), rol);
    }

    static Map<String, Object> aMapa(Incidente i) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("codigo", i.codigo());
        m.put("tipo", i.tipo().name());
        m.put("fuente", i.fuente());
        m.put("servicioAfectado", i.servicioAfectado());
        m.put("descripcion", i.descripcion());
        m.put("estado", i.estado().name());
        m.put("severidad", i.severidad() == null ? null : i.severidad().name());
        m.put("categoria", i.categoria());
        m.put("registradoPor", i.registradoPor());
        m.put("fechaRegistro", i.fechaRegistro().toString());
        if (i.diagnostico() != null) {
            m.put("diagnostico", Map.of("causaRaiz", i.diagnostico().causaRaiz(),
                    "confianza", i.diagnostico().confianzaPorcentaje(), "articulos", i.diagnostico().articulos()));
        }
        if (i.accion() != null) {
            m.put("accion", Map.of("descripcion", i.accion().descripcion(), "riesgo", i.accion().riesgo().name(),
                    "requiereAprobacion", i.accion().requiereAprobacion()));
        }
        m.put("nivelEscalamiento", i.nivelEscalamiento());
        m.put("solucionAplicada", i.solucionAplicada());
        m.put("fechaResolucion", i.fechaResolucion() == null ? null : i.fechaResolucion().toString());
        return m;
    }

    private static <E extends Enum<E>> E enumOrNull(Class<E> tipo, String valor) {
        return valor == null || valor.isBlank() ? null : Enum.valueOf(tipo, valor.strip().toUpperCase());
    }

    private static Map<String, String> cuerpo(HttpExchange ex) throws IOException {
        byte[] datos = ex.getRequestBody().readNBytes(MAX_CUERPO + 1);
        if (datos.length > MAX_CUERPO) {
            throw new Json.JsonInvalidoException("El cuerpo supera " + MAX_CUERPO + " bytes");
        }
        return Json.leerObjeto(new String(datos, StandardCharsets.UTF_8));
    }

    private static Map<String, String> query(HttpExchange ex) {
        Map<String, String> q = new HashMap<>();
        String raw = ex.getRequestURI().getRawQuery();
        if (raw == null) return q;
        for (String par : raw.split("&")) {
            String[] kv = par.split("=", 2);
            q.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                    kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "");
        }
        return q;
    }

    static void responder(HttpExchange ex, int codigo, Object cuerpo) throws IOException {
        byte[] bytes = Json.escribir(cuerpo).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(codigo, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    static List<String> rutas() {
        return List.of("/api/auth/login", "/api/incidentes", "/api/chatbot", "/api/metricas", "/api/salud");
    }
}
