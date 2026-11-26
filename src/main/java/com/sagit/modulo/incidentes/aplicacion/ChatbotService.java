package com.sagit.modulo.incidentes.aplicacion;

import com.sagit.modulo.incidentes.puerto.entrada.ChatbotUseCase.Respuesta;
import com.sagit.modulo.ia.puerto.salida.BaseConocimiento.Coincidencia;

import com.sagit.modulo.ia.puerto.salida.BaseConocimiento;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.incidentes.dominio.MotorClasificacion;
import com.sagit.modulo.incidentes.puerto.entrada.ChatbotUseCase;
import com.sagit.modulo.incidentes.puerto.salida.IncidenteRepository;
import com.sagit.modulo.usuarios.dominio.AccesoDenegadoException;
import com.sagit.modulo.usuarios.dominio.Actor;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * RF08: chatbot de incidentes. Intenciones: consultar ticket, listar mis tickets, reportar problema,
 * ayuda y, si no entiende, sugiere una solución de la base de conocimiento.
 */
public class ChatbotService implements ChatbotUseCase {

    private static final Pattern CODIGO = Pattern.compile("inc[-\\s]?0*(\\d{1,6})", Pattern.CASE_INSENSITIVE);
    private static final String AYUDA = """
            Puedo ayudarle con:
            • Consultar un ticket: escriba su código, por ejemplo INC-000001
            • Ver sus tickets: escriba "mis tickets"
            • Reportar un problema: escriba "reportar" y describa el problema
            • También puede describir su problema y le sugeriré una solución""";

    private final IncidenteRepository repositorio;
    private final RegistroIncidentesService registro;
    private final BaseConocimiento conocimiento;
    private final double umbral;

    public ChatbotService(IncidenteRepository repositorio, RegistroIncidentesService registro,
                          BaseConocimiento conocimiento, double umbral) {
        this.repositorio = repositorio;
        this.registro = registro;
        this.conocimiento = conocimiento;
        this.umbral = umbral;
    }

    @Override
    public Respuesta responder(Actor actor, String mensaje) {
        String original = mensaje == null ? "" : mensaje.strip();
        String t = MotorClasificacion.normalizar(original);
        if (t.isEmpty()) {
            return new Respuesta("Escriba su consulta. " + AYUDA, null);
        }

        Matcher m = CODIGO.matcher(t);
        if (m.find()) {
            return consultarTicket(actor, String.format("INC-%06d", Integer.parseInt(m.group(1))));
        }
        if (t.contains("mis tickets") || t.contains("mis incidentes") || t.contains("mis reportes")) {
            return misTickets(actor);
        }
        if (t.startsWith("reportar") || t.startsWith("registrar") || t.contains("crear ticket")) {
            String descripcion = original.replaceFirst("(?i)^(reportar|registrar|crear ticket)[:\\s]*", "").strip();
            if (descripcion.length() < 10) {
                return new Respuesta("Describa el problema después de la palabra reportar, por ejemplo: "
                        + "\"reportar el sistema de ventas no carga desde esta mañana\".", null);
            }
            Incidente i = registro.registrarDesdeChatbot(actor, descripcion);
            return new Respuesta("Registré su incidente " + i.codigo()
                    + ". Lo clasificaremos y diagnosticaremos automáticamente. Puede consultarlo escribiendo su código.", i.codigo());
        }
        if (t.matches("^(hola|buenas|buenos dias|buenas tardes|buenas noches|ayuda|help|\\?)\\b.*") && t.length() < 25) {
            return new Respuesta("Hola " + actor.nombre() + ". " + AYUDA, null);
        }

        List<Coincidencia> sugerencias = conocimiento.buscar(original, 1);
        if (!sugerencias.isEmpty() && sugerencias.get(0).similitud() >= umbral) {
            var a = sugerencias.get(0).articulo();
            return new Respuesta("Parece un caso de «" + a.titulo() + "».\nCausa probable: " + a.causa()
                    + "\nSugerencia: " + a.solucion()
                    + "\nSi el problema continúa, escriba \"reportar\" seguido de la descripción.", null);
        }
        return new Respuesta("No entendí su consulta. " + AYUDA, null);
    }

    private Respuesta consultarTicket(Actor actor, String codigo) {
        Optional<Incidente> encontrado = repositorio.buscarPorCodigo(codigo);
        if (encontrado.isEmpty()) {
            return new Respuesta("No encontré el ticket " + codigo + ". Verifique el código.", null);
        }
        Incidente i = encontrado.get();
        if (!actor.rol().esPersonalTi() && !i.registradoPor().equals(actor.usuario())) {
            throw new AccesoDenegadoException("Solo puede consultar sus propios tickets");
        }
        StringBuilder sb = new StringBuilder("Ticket ").append(i.codigo()).append(": ").append(i.estado().etiqueta());
        if (i.severidad() != null) sb.append(" | Severidad ").append(i.severidad().etiqueta());
        sb.append("\nServicio: ").append(i.servicioAfectado());
        if (i.diagnostico() != null) sb.append("\nDiagnóstico: ").append(i.diagnostico().causaRaiz());
        switch (i.estado()) {
            case PENDIENTE_APROBACION -> sb.append("\nLa solución espera la aprobación del Administrador de TI.");
            case ESCALADO -> sb.append("\nUn especialista de soporte está revisando su caso.");
            case RESUELTO -> sb.append("\nSolución aplicada: ").append(i.solucionAplicada());
            default -> sb.append("\nEl sistema está procesando su incidente.");
        }
        return new Respuesta(sb.toString(), i.codigo());
    }

    private Respuesta misTickets(Actor actor) {
        List<Incidente> propios = repositorio.listarPorRegistrador(actor.usuario()).stream()
                .sorted(Comparator.comparing(Incidente::fechaRegistro).reversed()).limit(5).toList();
        if (propios.isEmpty()) {
            return new Respuesta("No tiene tickets registrados. Escriba \"reportar\" y describa su problema.", null);
        }
        StringBuilder sb = new StringBuilder("Sus últimos tickets:");
        propios.forEach(i -> sb.append("\n• ").append(i.codigo()).append(" - ").append(i.estado().etiqueta())
                .append(" - ").append(i.servicioAfectado()));
        return new Respuesta(sb.toString(), null);
    }
}
