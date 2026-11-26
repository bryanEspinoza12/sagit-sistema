package com.sagit.comun.adaptador.salida.evento;

import com.sagit.comun.dominio.EventoDominio;
import com.sagit.comun.puerto.entrada.ManejadorEventos;
import com.sagit.comun.puerto.salida.PublicadorEventos;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Bus de eventos asíncrono en memoria: los agentes trabajan en segundo plano y la interfaz
 * responde de inmediato. En producción se reemplaza por un adaptador de Apache Kafka.
 */
public class BusEventosAsincrono implements PublicadorEventos, AutoCloseable {

    private static final Logger LOG = Logger.getLogger(BusEventosAsincrono.class.getName());
    private final List<ManejadorEventos> manejadores = new CopyOnWriteArrayList<>();
    private final ExecutorService hilo = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "sagit-agentes");
        t.setDaemon(true);
        return t;
    });
    private final AtomicInteger pendientes = new AtomicInteger();

    public void suscribir(ManejadorEventos manejador) {
        manejadores.add(manejador);
    }

    @Override
    public void publicar(EventoDominio evento) {
        pendientes.incrementAndGet();
        hilo.execute(() -> {
            try {
                for (ManejadorEventos m : manejadores) {
                    if (m.atiende(evento)) {
                        try {
                            m.manejar(evento);
                        } catch (RuntimeException ex) {
                            LOG.log(Level.WARNING, "Error al procesar " + evento, ex);
                        }
                    }
                }
            } finally {
                pendientes.decrementAndGet();
            }
        });
    }

    /** Espera a que no queden eventos por procesar (útil en pruebas y en la medición). */
    public boolean esperarInactividad(long maxMs) throws InterruptedException {
        long limite = System.currentTimeMillis() + maxMs;
        while (pendientes.get() > 0 && System.currentTimeMillis() < limite) {
            Thread.sleep(10);
        }
        return pendientes.get() == 0;
    }

    @Override
    public void close() throws InterruptedException {
        hilo.shutdown();
        hilo.awaitTermination(2, TimeUnit.SECONDS);
    }
}
