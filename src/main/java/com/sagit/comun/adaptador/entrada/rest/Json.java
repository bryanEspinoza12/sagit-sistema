package com.sagit.comun.adaptador.entrada.rest;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lector/escritor JSON minimo para objetos planos {"clave": "valor" | numero | true/false | null}.
 * Evita depender de librerias externas; suficiente para los mensajes de la HU-01.
 */
public final class Json {

    private Json() {
    }

    public static class JsonInvalidoException extends IllegalArgumentException {
        public JsonInvalidoException(String mensaje) {
            super(mensaje);
        }
    }

    /** Convierte un objeto JSON plano en un mapa. Los valores no textuales se devuelven como texto. */
    public static Map<String, String> leerObjeto(String texto) {
        if (texto == null) {
            throw new JsonInvalidoException("Cuerpo vacio");
        }
        Lector l = new Lector(texto);
        Map<String, String> mapa = new LinkedHashMap<>();
        l.espacios();
        l.esperar('{');
        l.espacios();
        if (l.ver() == '}') {
            l.pos++;
        } else {
            while (true) {
                l.espacios();
                String clave = l.cadena();
                l.espacios();
                l.esperar(':');
                l.espacios();
                mapa.put(clave, l.valor());
                l.espacios();
                char c = l.siguiente();
                if (c == '}') {
                    break;
                }
                if (c != ',') {
                    throw new JsonInvalidoException("Se esperaba ',' o '}' en la posicion " + (l.pos - 1));
                }
            }
        }
        l.espacios();
        if (l.pos != texto.length()) {
            throw new JsonInvalidoException("Contenido extra despues del objeto JSON");
        }
        return mapa;
    }

    /** Escribe un mapa como objeto JSON (admite valores anidados: mapas, listas, números y booleanos). */
    public static String escribirObjeto(Map<String, ?> mapa) {
        StringBuilder sb = new StringBuilder();
        escribir(sb, mapa);
        return sb.toString();
    }

    public static String escribir(Object valor) {
        StringBuilder sb = new StringBuilder();
        escribir(sb, valor);
        return sb.toString();
    }

    private static void escribir(StringBuilder sb, Object v) {
        if (v == null) {
            sb.append("null");
        } else if (v instanceof Number || v instanceof Boolean) {
            sb.append(v);
        } else if (v instanceof Map<?, ?> m) {
            sb.append('{');
            boolean primero = true;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (!primero) sb.append(',');
                primero = false;
                sb.append(texto(String.valueOf(e.getKey()))).append(':');
                escribir(sb, e.getValue());
            }
            sb.append('}');
        } else if (v instanceof Iterable<?> it) {
            sb.append('[');
            boolean primero = true;
            for (Object o : it) {
                if (!primero) sb.append(',');
                primero = false;
                escribir(sb, o);
            }
            sb.append(']');
        } else {
            sb.append(texto(v.toString()));
        }
    }

    static String texto(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }

    private static final class Lector {
        private final String s;
        private int pos;

        Lector(String s) {
            this.s = s;
        }

        char ver() {
            if (pos >= s.length()) {
                throw new JsonInvalidoException("JSON incompleto");
            }
            return s.charAt(pos);
        }

        char siguiente() {
            char c = ver();
            pos++;
            return c;
        }

        void esperar(char c) {
            if (siguiente() != c) {
                throw new JsonInvalidoException("Se esperaba '" + c + "' en la posicion " + (pos - 1));
            }
        }

        void espacios() {
            while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) {
                pos++;
            }
        }

        String valor() {
            char c = ver();
            if (c == '"') {
                return cadena();
            }
            if (c == '{' || c == '[') {
                throw new JsonInvalidoException("Solo se admiten valores simples");
            }
            int inicio = pos;
            while (pos < s.length() && ",} \t\r\n".indexOf(s.charAt(pos)) < 0) {
                pos++;
            }
            String literal = s.substring(inicio, pos);
            if (literal.equals("null")) {
                return null;
            }
            if (literal.equals("true") || literal.equals("false") || literal.matches("-?\\d+(\\.\\d+)?([eE][+-]?\\d+)?")) {
                return literal;
            }
            throw new JsonInvalidoException("Valor no valido: " + literal);
        }

        String cadena() {
            esperar('"');
            StringBuilder sb = new StringBuilder();
            while (true) {
                char c = siguiente();
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    char e = siguiente();
                    switch (e) {
                        case '"' -> sb.append('"');
                        case '\\' -> sb.append('\\');
                        case '/' -> sb.append('/');
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            if (pos + 4 > s.length()) {
                                throw new JsonInvalidoException("Escape \\u incompleto");
                            }
                            try {
                                sb.append((char) Integer.parseInt(s.substring(pos, pos + 4), 16));
                            } catch (NumberFormatException ex) {
                                throw new JsonInvalidoException("Escape \\u no valido");
                            }
                            pos += 4;
                        }
                        default -> throw new JsonInvalidoException("Escape no valido: \\" + e);
                    }
                } else {
                    sb.append(c);
                }
            }
        }
    }
}
