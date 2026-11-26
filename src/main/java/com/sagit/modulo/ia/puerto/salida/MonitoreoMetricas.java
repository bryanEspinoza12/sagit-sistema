package com.sagit.modulo.ia.puerto.salida;

/** Consulta de métricas al sistema de monitoreo (Prometheus) para verificar la recuperación (RF06). */
public interface MonitoreoMetricas {

    record EstadoMetricas(boolean normal, double cpu, double ram, String detalle) {
    }

    EstadoMetricas consultar(String servicio);
}
