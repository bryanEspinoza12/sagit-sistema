package com.sagit.modulo.incidentes.dominio;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Servicio de dominio de clasificación (RF02). Reglas:
 * - Problema común: la mayor severidad base de los problemas marcados.
 * - Problema complejo: según el impacto; sube a CRÍTICA si afecta un servicio crítico.
 * - Alerta automática o chatbot: según palabras clave de la descripción.
 */
public class MotorClasificacion {

    public record Clasificacion(Severidad severidad, String categoria) {
    }

    public Clasificacion clasificar(Incidente i) {
        return switch (i.tipo()) {
            case COMUN -> porProblemas(i);
            case COMPLEJO -> porDetalle(i.detalle(), i.textoParaDiagnostico());
            case AUTOMATICO, CHATBOT -> porPalabrasClave(i.textoParaDiagnostico());
        };
    }

    private Clasificacion porProblemas(Incidente i) {
        Severidad s = Severidad.BAJA;
        ProblemaComun principal = i.problemas().get(0);
        for (ProblemaComun p : i.problemas()) {
            if (p.severidadBase().compareTo(s) > 0) {
                principal = p;
            }
            s = s.maxima(p.severidadBase());
        }
        if (i.problemas().size() >= 3) {
            s = s.maxima(Severidad.MEDIA);
        }
        return new Clasificacion(s, principal.categoria());
    }

    private Clasificacion porDetalle(DetalleComplejo d, String texto) {
        Severidad s = d.impacto().severidad();
        if (d.servicioCritico() || d.usuariosAfectados() >= 50) {
            s = Severidad.CRITICA;
        } else if (d.usuariosAfectados() >= 10) {
            s = s.maxima(Severidad.ALTA);
        }
        return new Clasificacion(s, categoriaPorTexto(texto));
    }

    private Clasificacion porPalabrasClave(String texto) {
        String t = normalizar(texto);
        Severidad s;
        if (contiene(t, "caida", "caido", "down", "no responde", "fuera de servicio", "ransomware", "perdida de datos")) {
            s = Severidad.CRITICA;
        } else if (contiene(t, "95%", "90%", "critico", "error 500", "sin espacio", "saturad", "virus", "intrusion")) {
            s = Severidad.ALTA;
        } else if (contiene(t, "lento", "lentitud", "intermitente", "advertencia", "warning", "alto")) {
            s = Severidad.MEDIA;
        } else {
            s = Severidad.BAJA;
        }
        return new Clasificacion(s, categoriaPorTexto(texto));
    }

    static String categoriaPorTexto(String texto) {
        String t = normalizar(texto);
        if (contiene(t, "base de datos", "database", "sql", "db")) return "Base de datos";
        if (contiene(t, "red", "internet", "vpn", "dns", "switch", "router", "network")) return "Red";
        if (contiene(t, "memoria", "memory", "ram", "cpu", "disco", "disk", "servidor", "server")) return "Infraestructura";
        if (contiene(t, "virus", "malware", "phishing", "intrusion", "ransomware", "seguridad")) return "Seguridad";
        if (contiene(t, "correo", "email", "outlook")) return "Correo";
        if (contiene(t, "api", "aplicacion", "sistema", "web", "gateway", "erp", "ventas", "planilla")) return "Aplicaciones";
        if (contiene(t, "contrasena", "password", "login", "cuenta bloqueada", "credencial")) return "Accesos";
        return "General";
    }

    static boolean contiene(String texto, String... claves) {
        for (String c : claves) {
            if (texto.contains(c)) {
                return true;
            }
        }
        return false;
    }

    public static String normalizar(String s) {
        String sinTildes = Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT);
    }
}
