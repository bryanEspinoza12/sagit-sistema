package com.sagit.modulo.ia.adaptador.salida.infraestructura;

import java.util.Random;

/**
 * Simula la infraestructura de TI para la demostración: la ejecución tiene éxito con cierta probabilidad
 * y, tras ejecutarse, las métricas se normalizan con otra probabilidad.
 */
public class SimuladorInfraestructura {

    private final Random aleatorio;
    private final double probabilidadEjecucion;
    private final double probabilidadRecuperacion;
    private final long retardoMs;

    public SimuladorInfraestructura(long semilla, double probabilidadEjecucion, double probabilidadRecuperacion, long retardoMs) {
        this.aleatorio = semilla == 0 ? new Random() : new Random(semilla);
        this.probabilidadEjecucion = probabilidadEjecucion;
        this.probabilidadRecuperacion = probabilidadRecuperacion;
        this.retardoMs = retardoMs;
    }

    synchronized boolean sorteo(double probabilidad) {
        return aleatorio.nextDouble() < probabilidad;
    }

    synchronized double entre(double min, double max) {
        return min + aleatorio.nextDouble() * (max - min);
    }

    double probabilidadEjecucion() {
        return probabilidadEjecucion;
    }

    double probabilidadRecuperacion() {
        return probabilidadRecuperacion;
    }

    void esperar() {
        if (retardoMs <= 0) return;
        try {
            Thread.sleep(retardoMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
