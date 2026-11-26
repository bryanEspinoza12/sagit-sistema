package com.sagit.comun.fabrica;

import com.sagit.comun.configuracion.Configuracion;
import com.sagit.modulo.auditoria.puerto.salida.AuditoriaRepository;
import com.sagit.modulo.incidentes.puerto.salida.IncidenteRepository;
import com.sagit.modulo.usuarios.puerto.salida.UsuarioRepository;


/**
 * Patrón ABSTRACT FACTORY para el módulo de persistencia.
 *
 * Cada fábrica concreta crea una "familia" coherente de repositorios (todos en memoria o todos en SQL Server).
 * El resto del sistema solo conoce los puertos de salida, nunca las clases concretas.
 */
public interface FabricaRepositorios {

    IncidenteRepository crearIncidentes();

    UsuarioRepository crearUsuarios();

    AuditoriaRepository crearAuditoria();

    /** Factory Method: elige la fábrica concreta según {@code repositorio.tipo} en application.properties. */
    static FabricaRepositorios para(Configuracion cfg) {
        String tipo = cfg.texto("repositorio.tipo", "memoria");
        return switch (tipo) {
            case "sqlserver" -> new FabricaRepositoriosSqlServer(cfg.texto("bd.url", ""),
                    cfg.texto("bd.usuario", ""), cfg.texto("bd.clave", ""));
            case "memoria" -> new FabricaRepositoriosMemoria();
            default -> throw new IllegalArgumentException("repositorio.tipo desconocido: " + tipo);
        };
    }
}
