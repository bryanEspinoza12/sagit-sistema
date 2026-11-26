package com.sagit.modulo.usuarios.adaptador.salida.jdbc;

import com.sagit.comun.conexion.ConexionBD;
import com.sagit.comun.conexion.Procedimientos;
import com.sagit.modulo.usuarios.dominio.Rol;
import com.sagit.modulo.usuarios.dominio.Usuario;
import com.sagit.modulo.usuarios.puerto.salida.UsuarioRepository;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Adaptador de salida JDBC de cuentas de usuario.
 * Solo invoca procedimientos almacenados (sp_usuario_*) con la conexión del Singleton {@link ConexionBD}.
 */
public class UsuarioRepositoryJdbc implements UsuarioRepository {

    private final ConexionBD conexion;

    public UsuarioRepositoryJdbc() {
        this(ConexionBD.getInstancia());
    }

    UsuarioRepositoryJdbc(ConexionBD conexion) {
        this.conexion = conexion;
    }

    @Override
    public Optional<Usuario> buscar(String usuario) {
        try (Connection c = conexion.abrir(); CallableStatement cs = c.prepareCall(Procedimientos.USUARIO_BUSCAR)) {
            cs.setString(1, usuario == null ? "" : usuario.toLowerCase());
            try (ResultSet rs = cs.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw ConexionBD.traducir("buscar el usuario", e);
        }
    }

    /** sp_usuario_guardar inserta o actualiza la cuenta (MERGE). */
    @Override
    public void guardar(Usuario u) {
        try (Connection c = conexion.abrir(); CallableStatement cs = c.prepareCall(Procedimientos.USUARIO_GUARDAR)) {
            cs.setString(1, u.usuario());
            cs.setString(2, u.nombre());
            cs.setString(3, u.rol().name());
            cs.setString(4, u.hashClave());
            cs.setBoolean(5, u.activo());
            cs.setInt(6, u.intentosFallidos());
            cs.execute();
        } catch (SQLException e) {
            throw ConexionBD.traducir("guardar el usuario", e);
        }
    }

    @Override
    public List<Usuario> listar() {
        try (Connection c = conexion.abrir();
             CallableStatement cs = c.prepareCall(Procedimientos.USUARIO_LISTAR);
             ResultSet rs = cs.executeQuery()) {
            List<Usuario> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(mapear(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw ConexionBD.traducir("listar usuarios", e);
        }
    }

    private static Usuario mapear(ResultSet rs) throws SQLException {
        return new Usuario(rs.getString("usuario"), rs.getString("nombre"), Rol.valueOf(rs.getString("rol")),
                rs.getString("hash_clave"), rs.getBoolean("activo"), rs.getInt("intentos_fallidos"));
    }
}
