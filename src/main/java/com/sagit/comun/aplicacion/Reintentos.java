package com.sagit.comun.aplicacion;

import com.sagit.comun.puerto.salida.RepositorioNoDisponibleException;

import java.util.function.Supplier;

/** Reintenta una operación de persistencia cuando el almacenamiento no responde (ATAM, confiabilidad). */
public class Reintentos {

    private final int maxIntentos;
    private final long esperaMs;

    public Reintentos(int maxIntentos, long esperaMs) {
        this.maxIntentos = Math.max(1, maxIntentos);
        this.esperaMs = Math.max(0, esperaMs);
    }

    public <T> T ejecutar(Supplier<T> operacion) {
        RepositorioNoDisponibleException ultimo = null;
        for (int intento = 1; intento <= maxIntentos; intento++) {
            try {
                return operacion.get();
            } catch (RepositorioNoDisponibleException e) {
                ultimo = e;
                if (intento < maxIntentos && esperaMs > 0) {
                    try {
                        Thread.sleep(esperaMs * intento);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }
        throw ultimo;
    }

    public void ejecutar(Runnable operacion) {
        ejecutar(() -> {
            operacion.run();
            return null;
        });
    }
}
