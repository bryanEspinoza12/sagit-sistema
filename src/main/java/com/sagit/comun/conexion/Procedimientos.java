package com.sagit.comun.conexion;

/**
 * Catálogo de los procedimientos almacenados de sagit_db (ver sql/procedimientos_almacenados.sql).
 *
 * Las clases Java NO contienen sentencias SQL (SELECT, INSERT, UPDATE): solo invocan procedimientos
 * con la sintaxis de escape JDBC {@code {call ...}}. Toda la lógica de acceso a datos vive en la base.
 */
public final class Procedimientos {

    private Procedimientos() {
    }

    // ---------------------------------------------------------------- incidentes
    /** 36 parámetros: inserta o actualiza (MERGE) el incidente completo. */
    public static final String INCIDENTE_GUARDAR = llamada("sp_incidente_guardar", 36);
    public static final String INCIDENTE_BUSCAR_ID = llamada("sp_incidente_buscar_id", 1);
    public static final String INCIDENTE_BUSCAR_CODIGO = llamada("sp_incidente_buscar_codigo", 1);
    public static final String INCIDENTE_LISTAR = llamada("sp_incidente_listar", 0);
    public static final String INCIDENTE_LISTAR_REGISTRADOR = llamada("sp_incidente_listar_por_registrador", 1);
    /** 1 parámetro de salida (BIGINT). */
    public static final String INCIDENTE_SIGUIENTE_CODIGO = llamada("sp_incidente_siguiente_codigo", 1);
    /** 3 de entrada + 1 de salida (BIT). */
    public static final String INCIDENTE_EXISTE_RECIENTE = llamada("sp_incidente_existe_reciente", 4);

    // ---------------------------------------------------------------- usuarios
    public static final String USUARIO_BUSCAR = llamada("sp_usuario_buscar", 1);
    public static final String USUARIO_GUARDAR = llamada("sp_usuario_guardar", 6);
    public static final String USUARIO_LISTAR = llamada("sp_usuario_listar", 0);

    // ---------------------------------------------------------------- auditoría
    public static final String AUDITORIA_REGISTRAR = llamada("sp_auditoria_registrar", 5);
    public static final String AUDITORIA_POR_INCIDENTE = llamada("sp_auditoria_por_incidente", 1);
    public static final String AUDITORIA_RECIENTES = llamada("sp_auditoria_recientes", 1);

    private static String llamada(String nombre, int parametros) {
        String marcas = String.join(",", java.util.Collections.nCopies(parametros, "?"));
        return "{call dbo." + nombre + "(" + marcas + ")}";
    }
}
