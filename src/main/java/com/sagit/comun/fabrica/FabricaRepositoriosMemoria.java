package com.sagit.comun.fabrica;

import com.sagit.modulo.auditoria.adaptador.salida.memoria.AuditoriaRepositoryMemoria;
import com.sagit.modulo.auditoria.puerto.salida.AuditoriaRepository;
import com.sagit.modulo.incidentes.adaptador.salida.memoria.IncidenteRepositoryMemoria;
import com.sagit.modulo.incidentes.puerto.salida.IncidenteRepository;
import com.sagit.modulo.usuarios.adaptador.salida.memoria.UsuarioRepositoryMemoria;
import com.sagit.modulo.usuarios.puerto.salida.UsuarioRepository;


/** Fábrica concreta: repositorios en memoria (demostraciones y pruebas). */
public class FabricaRepositoriosMemoria implements FabricaRepositorios {

    @Override
    public IncidenteRepository crearIncidentes() {
        return new IncidenteRepositoryMemoria();
    }

    @Override
    public UsuarioRepository crearUsuarios() {
        return new UsuarioRepositoryMemoria();
    }

    @Override
    public AuditoriaRepository crearAuditoria() {
        return new AuditoriaRepositoryMemoria();
    }
}
