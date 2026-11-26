package com.sagit.comun.conexion;

import com.sagit.comun.puerto.salida.RepositorioNoDisponibleException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.SQLTransientException;

/**
 * Patrón SINGLETON: única instancia que gestiona la conexión entre Java y SQL Server.
 *
 * <ul>
 *   <li>El constructor es privado: nadie puede hacer {@code new ConexionBD(...)}.</li>
 *   <li>{@link #inicializar} se llama una sola vez desde la raíz de composición con los datos de
 *       {@code application.properties}; después todos los repositorios usan {@link #getInstancia()}.</li>
 *   <li>Es seguro con varios hilos (agentes asíncronos): inicialización sincronizada y campo {@code volatile}.</li>
 * </ul>
 *
 * Cada operación abre una conexión corta con {@link #abrir()} y la cierra con try-with-resources;
 * el Singleton centraliza la configuración, el driver y la traducción de errores.
 */
public final class ConexionBD {

    private static volatile ConexionBD instancia;

    private final String url;
    private final String usuario;
    private final String clave;

    private ConexionBD(String url, String usuario, String clave) {
        this.url = url;
        this.usuario = usuario;
        this.clave = clave;
    }

    /** Crea la instancia única. Si ya existe con los mismos datos, la devuelve; con otros datos falla. */
    public static synchronized ConexionBD inicializar(String url, String usuario, String clave) {
        if (instancia == null) {
            instancia = new ConexionBD(url, usuario, clave);
        } else if (!instancia.url.equals(url) || !instancia.usuario.equals(usuario)) {
            throw new IllegalStateException("ConexionBD ya fue inicializada con otra configuración");
        }
        return instancia;
    }

    /** Punto de acceso global a la instancia única. */
    public static ConexionBD getInstancia() {
        ConexionBD c = instancia;
        if (c == null) {
            throw new IllegalStateException("ConexionBD no inicializada: llame primero a ConexionBD.inicializar(...)");
        }
        return c;
    }

    public Connection abrir() throws SQLException {
        return DriverManager.getConnection(url, usuario, clave);
    }

    public boolean disponible() {
        try (Connection c = abrir()) {
            return c.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }

    /** Errores de conexión (SQLState 08xxx o transitorios) se tratan como "no disponible". */
    public static RuntimeException traducir(String operacion, SQLException e) {
        String estado = e.getSQLState();
        if (e instanceof SQLTransientException || (estado != null && estado.startsWith("08"))) {
            return new RepositorioNoDisponibleException("SQL Server no disponible al " + operacion, e);
        }
        return new IllegalStateException("Error de SQL Server al " + operacion + ": " + e.getMessage(), e);
    }

    /** Solo para pruebas: permite reiniciar el Singleton. */
    static synchronized void reiniciarParaPruebas() {
        instancia = null;
    }
}
