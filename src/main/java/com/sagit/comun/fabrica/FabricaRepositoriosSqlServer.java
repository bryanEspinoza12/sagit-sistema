package com.sagit.comun.fabrica;

import com.sagit.comun.conexion.ConexionBD;
import com.sagit.modulo.auditoria.adaptador.salida.jdbc.AuditoriaRepositoryJdbc;
import com.sagit.modulo.auditoria.puerto.salida.AuditoriaRepository;
import com.sagit.modulo.incidentes.adaptador.salida.jdbc.IncidenteRepositoryJdbc;
import com.sagit.modulo.incidentes.puerto.salida.IncidenteRepository;
import com.sagit.modulo.usuarios.adaptador.salida.jdbc.UsuarioRepositoryJdbc;
import com.sagit.modulo.usuarios.puerto.salida.UsuarioRepository;


/** Fábrica concreta: repositorios JDBC sobre SQL Server. Inicializa el Singleton {@link ConexionBD}. */
public class FabricaRepositoriosSqlServer implements FabricaRepositorios {

    public FabricaRepositoriosSqlServer(String url, String usuario, String clave) {
        ConexionBD.inicializar(url, usuario, clave);
    }

    @Override
    public IncidenteRepository crearIncidentes() {
        return new IncidenteRepositoryJdbc();
    }

    @Override
    public UsuarioRepository crearUsuarios() {
        return new UsuarioRepositoryJdbc();
    }

    @Override
    public AuditoriaRepository crearAuditoria() {
        return new AuditoriaRepositoryJdbc();
    }
}
