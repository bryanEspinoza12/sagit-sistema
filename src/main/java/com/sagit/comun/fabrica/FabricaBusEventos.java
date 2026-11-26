package com.sagit.comun.fabrica;

import com.sagit.comun.adaptador.salida.evento.BusEventosAsincrono;
import com.sagit.comun.adaptador.salida.evento.BusEventosSincrono;
import com.sagit.comun.puerto.entrada.ManejadorEventos;
import com.sagit.comun.puerto.salida.PublicadorEventos;

import java.util.function.Consumer;

/**
 * Patrón FACTORY METHOD para el módulo de eventos: crea el bus síncrono (pruebas) o asíncrono (producción).
 * Devuelve el publicador junto con la forma de suscribir manejadores.
 */
public final class FabricaBusEventos {

    /** Bus creado y su operación de suscripción. */
    public record Bus(PublicadorEventos publicador, Consumer<ManejadorEventos> suscribir) {
    }

    private FabricaBusEventos() {
    }

    public static Bus crear(boolean sincrono) {
        if (sincrono) {
            BusEventosSincrono b = new BusEventosSincrono();
            return new Bus(b, b::suscribir);
        }
        BusEventosAsincrono b = new BusEventosAsincrono();
        return new Bus(b, b::suscribir);
    }
}
