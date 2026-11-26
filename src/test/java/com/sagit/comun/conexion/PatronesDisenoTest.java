package com.sagit.comun.conexion;

import com.sagit.comun.configuracion.Configuracion;
import com.sagit.comun.fabrica.FabricaRepositorios;
import com.sagit.comun.fabrica.FabricaRepositoriosMemoria;
import com.sagit.modulo.incidentes.adaptador.salida.memoria.IncidenteRepositoryMemoria;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Verifica Singleton, Factory y que el acceso a datos use solo procedimientos almacenados. */
class PatronesDisenoTest {

    @Test
    void singletonDevuelveSiempreLaMismaInstancia() {
        ConexionBD a = ConexionBD.inicializar("jdbc:sqlserver://localhost;databaseName=sagit_db", "sa", "x");
        ConexionBD b = ConexionBD.getInstancia();
        assertSame(a, b);
        assertThrows(IllegalStateException.class,
                () -> ConexionBD.inicializar("jdbc:sqlserver://otro;databaseName=x", "otro", "y"));
    }

    @Test
    void fabricaCreaRepositoriosEnMemoria() {
        System.setProperty("repositorio.tipo", "memoria");
        FabricaRepositorios f = FabricaRepositorios.para(new Configuracion());
        assertInstanceOf(FabricaRepositoriosMemoria.class, f);
        assertInstanceOf(IncidenteRepositoryMemoria.class, f.crearIncidentes());
    }

    @Test
    void adaptadoresJdbcNoContienenSentenciasSql() throws IOException {
        Pattern sql = Pattern.compile("\"[^\"]*\\b(SELECT|INSERT\\s+INTO|UPDATE\\s+dbo|DELETE\\s+FROM)\\b",
                Pattern.CASE_INSENSITIVE);
        try (Stream<Path> s = Files.walk(Path.of("src/main/java/com/sagit"))) {
            List<Path> conSql = s.filter(f -> f.toString().endsWith(".java")
                    && f.toString().replace('\\', '/').matches(".*/(jdbc|conexion)/.*")).filter(f -> {
                try {
                    return sql.matcher(Files.readString(f)).find();
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            }).toList();
            assertTrue(conSql.isEmpty(), "Sentencias SQL dentro de Java: " + conSql);
        }
    }
}
