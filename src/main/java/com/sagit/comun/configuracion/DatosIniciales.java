package com.sagit.comun.configuracion;

import com.sagit.modulo.incidentes.puerto.entrada.RegistrarIncidenteUseCase.ComandoAutomatico;
import com.sagit.modulo.incidentes.puerto.entrada.RegistrarIncidenteUseCase.ComandoComplejo;
import com.sagit.modulo.incidentes.puerto.entrada.RegistrarIncidenteUseCase.ComandoComun;

import com.sagit.modulo.incidentes.dominio.DetalleComplejo;
import com.sagit.modulo.incidentes.dominio.Impacto;
import com.sagit.modulo.incidentes.dominio.ProblemaComun;
import com.sagit.modulo.usuarios.dominio.Actor;
import com.sagit.modulo.usuarios.dominio.Rol;
import com.sagit.modulo.usuarios.dominio.Usuario;

import java.util.List;
import java.util.logging.Logger;

/** Crea las cuentas iniciales y, si se pide, incidentes de demostración que recorren todo el flujo. */
public final class DatosIniciales {

    private static final Logger LOG = Logger.getLogger(DatosIniciales.class.getName());

    public record Cuenta(String usuario, String nombre, Rol rol, String clave) {
    }

    public static final List<Cuenta> CUENTAS = List.of(
            new Cuenta("admin", "Lucía Mendoza", Rol.ADMINISTRADOR_TI, "Admin123*"),
            new Cuenta("soporte", "Carlos Rojas", Rol.SOPORTE_TI, "Soporte123*"),
            new Cuenta("usuario", "Ana Torres", Rol.USUARIO_FINAL, "Usuario123*"),
            new Cuenta("monitoreo", "Prometheus AlertManager", Rol.MONITOREO, "Monitoreo123*"));

    private DatosIniciales() {
    }

    public static void cargar(Contenedor c) {
        for (Cuenta cu : CUENTAS) {
            if (c.usuarios.buscar(cu.usuario()).isEmpty()) {
                c.usuarios.guardar(new Usuario(cu.usuario(), cu.nombre(), cu.rol(), c.cifrador.cifrar(cu.clave()), true, 0));
                LOG.info("Cuenta inicial creada: " + cu.usuario());
            }
        }
        if (c.cfg.booleano("datos.demo", true) && c.incidentes.listar().isEmpty()) {
            Actor usuario = c.usuarios.buscar("usuario").orElseThrow().comoActor();
            Actor monitoreo = c.usuarios.buscar("monitoreo").orElseThrow().comoActor();
            c.registro.registrarComun(usuario, new ComandoComun(List.of(ProblemaComun.IMPRESORA),
                    "Impresora del 2do piso", "La impresora no imprime desde la mañana"));
            c.registro.registrarComun(usuario, new ComandoComun(List.of(ProblemaComun.OLVIDE_CONTRASENA), "", ""));
            c.registro.registrarComplejo(usuario, new ComandoComplejo("Sistema de ventas (ERP)",
                    "El sistema de ventas no abre y muestra un error al iniciar",
                    new DetalleComplejo(Impacto.AREA, "Desde ayer a las 16:00", "Reinicié la PC y reinstalé el acceso directo",
                            "Toda el área de ventas no puede registrar pedidos y se están perdiendo clientes", false, 12)));
            c.registro.registrarAutomatico(monitoreo, new ComandoAutomatico("Prometheus-AlertManager",
                    "Database-Cluster-01", "High Memory Usage Alert (> 95%) en la base de datos"));
            c.registro.registrarAutomatico(monitoreo, new ComandoAutomatico("Prometheus-AlertManager",
                    "API-Gateway", "El API Gateway no responde (caída del servicio)"));
            c.esperarAgentes(10_000);
            LOG.info("Incidentes de demostración creados");
        }
    }
}
