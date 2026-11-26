package com.sagit.modulo.auditoria.adaptador.salida.jdbc;

import com.sagit.comun.conexion.ConexionBD;
import com.sagit.comun.conexion.Procedimientos;
import com.sagit.modulo.auditoria.dominio.EventoAuditoria;
import com.sagit.modulo.auditoria.puerto.salida.AuditoriaRepository;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Adaptador de salida JDBC de la auditoría (RNF05).
 * Solo invoca procedimientos almacenados (sp_auditoria_*) con la conexión del Singleton {@link ConexionBD}.
 */
public class AuditoriaRepositoryJdbc implements AuditoriaRepository {

    private final ConexionBD conexion;

    public AuditoriaRepositoryJdbc() {
        this(ConexionBD.getInstancia());
    }

    AuditoriaRepositoryJdbc(ConexionBD conexion) {
        this.conexion = conexion;
    }

    @Override
    public void registrar(EventoAuditoria e) {
        try (Connection c = conexion.abrir(); CallableStatement cs = c.prepareCall(Procedimientos.AUDITORIA_REGISTRAR)) {
            cs.setTimestamp(1, Timestamp.valueOf(e.fecha()));
            cs.setString(2, e.usuario());
            cs.setString(3, e.accion());
            cs.setString(4, e.codigoIncidente());
            cs.setString(5, e.detalle());
            cs.execute();
        } catch (SQLException ex) {
            throw ConexionBD.traducir("registrar auditoría", ex);
        }
    }

    @Override
    public List<EventoAuditoria> porIncidente(String codigo) {
        try (Connection c = conexion.abrir();
             CallableStatement cs = c.prepareCall(Procedimientos.AUDITORIA_POR_INCIDENTE)) {
            cs.setString(1, codigo);
            return leer(cs);
        } catch (SQLException e) {
            throw ConexionBD.traducir("consultar auditoría", e);
        }
    }

    @Override
    public List<EventoAuditoria> recientes(int limite) {
        try (Connection c = conexion.abrir(); CallableStatement cs = c.prepareCall(Procedimientos.AUDITORIA_RECIENTES)) {
            cs.setInt(1, Math.max(1, limite));
            return leer(cs);
        } catch (SQLException e) {
            throw ConexionBD.traducir("consultar auditoría", e);
        }
    }

    private static List<EventoAuditoria> leer(CallableStatement cs) throws SQLException {
        List<EventoAuditoria> lista = new ArrayList<>();
        try (ResultSet rs = cs.executeQuery()) {
            while (rs.next()) {
                lista.add(new EventoAuditoria(rs.getTimestamp("fecha").toLocalDateTime(), rs.getString("usuario"),
                        rs.getString("accion"), rs.getString("codigo_incidente"), rs.getString("detalle")));
            }
        }
        return lista;
    }
}
