package com.sagit.comun.configuracion;

import com.sagit.comun.adaptador.entrada.gui.PuertosGui;
import com.sagit.comun.adaptador.entrada.gui.Estilos;
import com.sagit.comun.adaptador.entrada.rest.ApiController;
import com.sagit.comun.adaptador.entrada.rest.ServidorApiHttps;
import com.sagit.comun.adaptador.entrada.rest.TokenJwt;
import com.sagit.modulo.usuarios.adaptador.entrada.gui.LoginFrame;

import java.awt.GraphicsEnvironment;
import javax.swing.SwingUtilities;

/**
 * Punto de arranque del SA-GIT. Argumentos: "gui", "api" o "ambos" (por defecto, app.modo).
 * Crea el contenedor (raíz de composición), carga los datos iniciales y levanta los adaptadores de entrada.
 */
public final class AplicacionSagit {

    private AplicacionSagit() {
    }

    public static void main(String[] args) throws Exception {
        Configuracion cfg = new Configuracion();
        String modo = args.length > 0 ? args[0] : cfg.texto("app.modo", "ambos");
        Contenedor c = new Contenedor(cfg, false);
        DatosIniciales.cargar(c);

        System.out.println("==============================================================");
        System.out.println(" SA-GIT iniciado | almacenamiento: " + cfg.texto("repositorio.tipo", "memoria"));

        if (modo.equals("api") || modo.equals("ambos")) {
            TokenJwt tokens = new TokenJwt(cfg.texto("jwt.secreto", ""), c.reloj);
            ApiController api = new ApiController(c.autenticacion, c.registro, c.consulta, c.aprobacion, c.chatbot,
                    tokens, cfg.entero("jwt.horas", 8) * 3600L);
            ServidorApiHttps servidor = new ServidorApiHttps(cfg.entero("servidor.puerto", 8443), cfg.contextoSsl(),
                    cfg.entero("servidor.hilos", 20), api, c.incidentes::disponible);
            servidor.iniciar();
            Runtime.getRuntime().addShutdownHook(new Thread(servidor::detener));
            System.out.println(" API REST:  https://localhost:" + servidor.puerto() + "/api   (salud: /api/salud)");
        }
        System.out.println(" Cuentas:   admin / Admin123*   soporte / Soporte123*   usuario / Usuario123*");
        System.out.println("==============================================================");

        if ((modo.equals("gui") || modo.equals("ambos")) && !GraphicsEnvironment.isHeadless()) {
            PuertosGui puertos = new PuertosGui(c.autenticacion, c.gestionUsuarios, c.registro, c.aprobacion,
                    c.atencion, c.consulta, c.chatbot);
            boolean demo = cfg.booleano("login.mostrar.cuentas", true);
            SwingUtilities.invokeLater(() -> {
                Estilos.instalar();
                new LoginFrame(puertos, demo).setVisible(true);
            });
        }
    }
}
