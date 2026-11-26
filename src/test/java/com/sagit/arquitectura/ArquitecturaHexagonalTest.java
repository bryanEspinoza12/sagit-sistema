package com.sagit.arquitectura;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Verifica la regla de dependencias hexagonal dentro de CADA módulo
 * (com.sagit.modulo.* y com.sagit.comun): las dependencias solo apuntan hacia el núcleo
 * (dominio ← puertos ← aplicación ← adaptadores).
 */
class ArquitecturaHexagonalTest {

    private static final Path FUENTES = Path.of("src", "main", "java", "com", "sagit");
    private static final String INFRA = "com\\.sagit\\.comun\\.(configuracion|fabrica|conexion)";

    /** Revisa todos los archivos cuyo paquete contiene la capa indicada (p. ej. "/dominio/"). */
    private static void sinViolaciones(String capa, String... prohibidos) throws IOException {
        List<Pattern> patrones = Stream.of(prohibidos).map(p -> Pattern.compile("^import\\s+(static\\s+)?" + p)).toList();
        List<String> errores = new ArrayList<>();
        try (Stream<Path> archivos = Files.walk(FUENTES)) {
            for (Path f : archivos.filter(x -> x.toString().endsWith(".java")
                    && x.toString().replace('\\', '/').contains(capa)).toList()) {
                for (String linea : Files.readAllLines(f)) {
                    String l = linea.strip();
                    for (Pattern p : patrones) {
                        if (p.matcher(l).find()) {
                            errores.add(f.getFileName() + " -> " + l);
                        }
                    }
                }
            }
        }
        assertTrue(errores.isEmpty(), "Dependencias prohibidas en la capa " + capa + ": " + errores);
    }

    @Test
    void elDominioNoDependeDeNadaExterno() throws IOException {
        sinViolaciones("/dominio/", "com\\.sagit\\.[\\w.]*\\.(puerto|aplicacion|adaptador)\\.", INFRA,
                "java\\.sql", "javax\\.swing", "java\\.awt", "com\\.sun\\.net", "java\\.net");
    }

    @Test
    void losPuertosSoloDependenDelDominio() throws IOException {
        sinViolaciones("/puerto/", "com\\.sagit\\.[\\w.]*\\.(aplicacion|adaptador)\\.", INFRA, "java\\.sql", "javax\\.swing");
    }

    @Test
    void laAplicacionNoConoceAdaptadores() throws IOException {
        sinViolaciones("/aplicacion/", "com\\.sagit\\.[\\w.]*\\.adaptador\\.", INFRA, "java\\.sql", "javax\\.swing",
                "java\\.awt", "com\\.sun\\.net");
    }

    @Test
    void losAdaptadoresDeEntradaUsanSoloPuertosDeEntrada() throws IOException {
        sinViolaciones("/adaptador/entrada/", "com\\.sagit\\.[\\w.]*\\.adaptador\\.salida\\.",
                "com\\.sagit\\.[\\w.]*\\.aplicacion\\.",
                "com\\.sagit\\.[\\w.]*\\.puerto\\.salida\\.(?!RepositorioNoDisponibleException)",
                "com\\.sagit\\.comun\\.conexion", "java\\.sql");
    }

    @Test
    void losAdaptadoresDeSalidaNoConocenLaEntradaNiLaAplicacion() throws IOException {
        sinViolaciones("/adaptador/salida/", "com\\.sagit\\.[\\w.]*\\.adaptador\\.entrada\\.",
                "com\\.sagit\\.[\\w.]*\\.aplicacion\\.", "com\\.sagit\\.comun\\.(configuracion|fabrica)", "javax\\.swing");
    }
}
