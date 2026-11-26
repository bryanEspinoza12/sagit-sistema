package com.sagit.modulo.incidentes.adaptador.salida.jdbc;

import com.sagit.modulo.incidentes.dominio.AccionCorrectiva.NivelRiesgo;

import com.sagit.comun.conexion.ConexionBD;
import com.sagit.comun.conexion.Procedimientos;
import com.sagit.modulo.incidentes.dominio.AccionCorrectiva;
import com.sagit.modulo.incidentes.dominio.Decision;
import com.sagit.modulo.incidentes.dominio.DetalleComplejo;
import com.sagit.modulo.incidentes.dominio.Diagnostico;
import com.sagit.modulo.incidentes.dominio.EstadoIncidente;
import com.sagit.modulo.incidentes.dominio.Impacto;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.incidentes.dominio.ProblemaComun;
import com.sagit.modulo.incidentes.dominio.Severidad;
import com.sagit.modulo.incidentes.dominio.TipoReporte;
import com.sagit.modulo.incidentes.puerto.salida.IncidenteRepository;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Adaptador de salida JDBC del agregado Incidente.
 *
 * Implementa el puerto {@link IncidenteRepository} invocando SOLO procedimientos almacenados de SQL Server
 * mediante {@link CallableStatement}; no contiene sentencias SQL. La conexión se obtiene del Singleton
 * {@link ConexionBD}.
 */
public class IncidenteRepositoryJdbc implements IncidenteRepository {

    private final ConexionBD conexion;

    public IncidenteRepositoryJdbc() {
        this(ConexionBD.getInstancia());
    }

    IncidenteRepositoryJdbc(ConexionBD conexion) {
        this.conexion = conexion;
    }

    /** sp_incidente_guardar hace MERGE: inserta si el id no existe y actualiza si existe. */
    @Override
    public void guardar(Incidente i) {
        try (Connection c = conexion.abrir(); CallableStatement cs = c.prepareCall(Procedimientos.INCIDENTE_GUARDAR)) {
            int k = 1;
            cs.setString(k++, i.id());
            cs.setString(k++, i.codigo());
            cs.setString(k++, i.tipo().name());
            cs.setString(k++, i.fuente());
            cs.setString(k++, i.servicioAfectado());
            cs.setString(k++, i.descripcion());
            cs.setString(k++, String.join(",", i.problemas().stream().map(Enum::name).toList()));
            DetalleComplejo d = i.detalle();
            texto(cs, k++, d == null ? null : d.impacto().name());
            texto(cs, k++, d == null ? null : d.desdeCuando());
            texto(cs, k++, d == null ? null : d.pasosIntentados());
            texto(cs, k++, d == null ? null : d.justificacion());
            booleano(cs, k++, d == null ? null : d.servicioCritico());
            if (d == null) cs.setNull(k++, Types.INTEGER); else cs.setInt(k++, d.usuariosAfectados());
            cs.setString(k++, i.registradoPor());
            fecha(cs, k++, i.fechaRegistro());
            cs.setString(k++, i.estado().name());
            texto(cs, k++, i.severidad() == null ? null : i.severidad().name());
            texto(cs, k++, i.categoria());
            k = diagnosticoAccionDecision(cs, k, i);
            texto(cs, k++, i.resultadoEjecucion());
            cs.setInt(k++, i.nivelEscalamiento());
            texto(cs, k++, i.motivoEscalamiento());
            texto(cs, k++, i.solucionAplicada());
            fecha(cs, k++, i.fechaResolucion());
            fecha(cs, k, i.fechaActualizacion());
            cs.execute();
        } catch (SQLException e) {
            throw ConexionBD.traducir("guardar el incidente", e);
        }
    }

    /** Escribe las 12 columnas de diagnóstico, acción y decisión; devuelve el siguiente índice. */
    private static int diagnosticoAccionDecision(CallableStatement ps, int k, Incidente i) throws SQLException {
        Diagnostico g = i.diagnostico();
        texto(ps, k++, g == null ? null : g.causaRaiz());
        if (g == null) ps.setNull(k++, Types.FLOAT); else ps.setDouble(k++, g.confianza());
        texto(ps, k++, g == null ? null : String.join("\n", g.articulos()));
        fecha(ps, k++, g == null ? null : g.fecha());
        AccionCorrectiva a = i.accion();
        texto(ps, k++, a == null ? null : a.descripcion());
        texto(ps, k++, a == null ? null : a.comando());
        texto(ps, k++, a == null ? null : a.riesgo().name());
        booleano(ps, k++, a == null ? null : a.requiereAprobacion());
        Decision de = i.decision();
        booleano(ps, k++, de == null ? null : de.aprobada());
        texto(ps, k++, de == null ? null : de.decididoPor());
        texto(ps, k++, de == null ? null : de.motivo());
        fecha(ps, k++, de == null ? null : de.fecha());
        return k;
    }

    @Override
    public Optional<Incidente> buscarPorId(String id) {
        return consultar(Procedimientos.INCIDENTE_BUSCAR_ID, id).stream().findFirst();
    }

    @Override
    public Optional<Incidente> buscarPorCodigo(String codigo) {
        return consultar(Procedimientos.INCIDENTE_BUSCAR_CODIGO, codigo).stream().findFirst();
    }

    @Override
    public List<Incidente> listar() {
        return consultar(Procedimientos.INCIDENTE_LISTAR);
    }

    @Override
    public List<Incidente> listarPorRegistrador(String usuario) {
        return consultar(Procedimientos.INCIDENTE_LISTAR_REGISTRADOR, usuario);
    }

    /** sp_incidente_siguiente_codigo devuelve el siguiente valor de la secuencia en un parámetro OUTPUT. */
    @Override
    public String siguienteCodigo() {
        try (Connection c = conexion.abrir();
             CallableStatement cs = c.prepareCall(Procedimientos.INCIDENTE_SIGUIENTE_CODIGO)) {
            cs.registerOutParameter(1, Types.BIGINT);
            cs.execute();
            return String.format("INC-%06d", cs.getLong(1));
        } catch (SQLException e) {
            throw ConexionBD.traducir("generar el código", e);
        }
    }

    @Override
    public boolean existeReciente(String fuente, String servicio, LocalDateTime desde) {
        try (Connection c = conexion.abrir();
             CallableStatement cs = c.prepareCall(Procedimientos.INCIDENTE_EXISTE_RECIENTE)) {
            cs.setString(1, servicio);
            cs.setString(2, fuente);
            cs.setTimestamp(3, Timestamp.valueOf(desde));
            cs.registerOutParameter(4, Types.BIT);
            cs.execute();
            return cs.getBoolean(4);
        } catch (SQLException e) {
            throw ConexionBD.traducir("buscar duplicados", e);
        }
    }

    @Override
    public boolean disponible() {
        return conexion.disponible();
    }

    private List<Incidente> consultar(String procedimiento, String... parametros) {
        try (Connection c = conexion.abrir(); CallableStatement cs = c.prepareCall(procedimiento)) {
            for (int k = 0; k < parametros.length; k++) {
                cs.setString(k + 1, parametros[k]);
            }
            List<Incidente> lista = new ArrayList<>();
            try (ResultSet rs = cs.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
            return lista;
        } catch (SQLException e) {
            throw ConexionBD.traducir("consultar incidentes", e);
        }
    }

    private static Incidente mapear(ResultSet rs) throws SQLException {
        String problemasTxt = rs.getString("problemas");
        List<ProblemaComun> problemas = problemasTxt == null || problemasTxt.isBlank() ? List.of()
                : Arrays.stream(problemasTxt.split(",")).map(ProblemaComun::valueOf).toList();
        DetalleComplejo detalle = null;
        if (rs.getString("det_impacto") != null) {
            detalle = new DetalleComplejo(Impacto.valueOf(rs.getString("det_impacto")), rs.getString("det_desde"),
                    rs.getString("det_pasos"), rs.getString("det_justificacion"),
                    rs.getBoolean("det_servicio_critico"), rs.getInt("det_usuarios"));
        }
        Diagnostico diag = null;
        if (rs.getString("diag_causa") != null) {
            String arts = rs.getString("diag_articulos");
            diag = new Diagnostico(rs.getString("diag_causa"), rs.getDouble("diag_confianza"),
                    arts == null || arts.isBlank() ? List.of() : List.of(arts.split("\n")), fecha(rs, "diag_fecha"));
        }
        AccionCorrectiva acc = null;
        if (rs.getString("acc_descripcion") != null) {
            acc = new AccionCorrectiva(rs.getString("acc_descripcion"), rs.getString("acc_comando"),
                    NivelRiesgo.valueOf(rs.getString("acc_riesgo")), rs.getBoolean("acc_requiere"));
        }
        Decision dec = null;
        if (rs.getString("dec_por") != null) {
            dec = new Decision(rs.getBoolean("dec_aprobada"), rs.getString("dec_por"), rs.getString("dec_motivo"),
                    fecha(rs, "dec_fecha"));
        }
        String sev = rs.getString("severidad");
        return new Incidente(rs.getString("id"), rs.getString("codigo"), TipoReporte.valueOf(rs.getString("tipo")),
                rs.getString("fuente"), rs.getString("servicio_afectado"), rs.getString("descripcion"), problemas,
                detalle, rs.getString("registrado_por"), fecha(rs, "fecha_registro"),
                EstadoIncidente.valueOf(rs.getString("estado")), sev == null ? null : Severidad.valueOf(sev),
                rs.getString("categoria"), diag, acc, dec, rs.getString("resultado_ejecucion"),
                rs.getInt("nivel_escalamiento"), rs.getString("motivo_escalamiento"),
                rs.getString("solucion_aplicada"), fecha(rs, "fecha_resolucion"), fecha(rs, "fecha_actualizacion"));
    }

    private static void texto(CallableStatement ps, int k, String v) throws SQLException {
        if (v == null) ps.setNull(k, Types.NVARCHAR); else ps.setString(k, v);
    }

    private static void booleano(CallableStatement ps, int k, Boolean v) throws SQLException {
        if (v == null) ps.setNull(k, Types.BIT); else ps.setBoolean(k, v);
    }

    private static void fecha(CallableStatement ps, int k, LocalDateTime v) throws SQLException {
        if (v == null) ps.setNull(k, Types.TIMESTAMP); else ps.setTimestamp(k, Timestamp.valueOf(v));
    }

    private static LocalDateTime fecha(ResultSet rs, String columna) throws SQLException {
        Timestamp t = rs.getTimestamp(columna);
        return t == null ? null : t.toLocalDateTime();
    }
}
