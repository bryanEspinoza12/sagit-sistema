package com.sagit.comun.adaptador.salida.evento;

import com.sagit.comun.dominio.EventoDominio;
import com.sagit.comun.puerto.entrada.ManejadorEventos;
import com.sagit.comun.puerto.salida.PublicadorEventos;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Bus de eventos en el mismo hilo (determinista): ideal para pruebas. */
public class BusEventosSincrono implements PublicadorEventos {

    private static final Logger LOG = Logger.getLogger(BusEventosSincrono.class.getName());
    private final List<ManejadorEventos> manejadores = new CopyOnWriteArrayList<>();
    private final Deque<EventoDominio> cola = new ArrayDeque<>();
    private boolean procesando;

    public void suscribir(ManejadorEventos manejador) {
        manejadores.add(manejador);
    }

    @Override
    public synchronized void publicar(EventoDominio evento) {
        cola.addLast(evento);
        if (procesando) {
            return; // se procesa al terminar el evento actual (evita recursión)
        }
        procesando = true;
        try {
            while (!cola.isEmpty()) {
                EventoDominio e = cola.pollFirst();
                for (ManejadorEventos m : manejadores) {
                    if (m.atiende(e)) {
                        try {
                            m.manejar(e);
                        } catch (RuntimeException ex) {
                            LOG.log(Level.WARNING, "Error al procesar " + e, ex);
                        }
                    }
                }
            }
        } finally {
            procesando = false;
        }
    }
}
