package com.sagit.modulo.incidentes.adaptador.salida.memoria;

import com.sagit.comun.puerto.salida.RepositorioNoDisponibleException;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.incidentes.puerto.salida.IncidenteRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Adaptador de salida en memoria (para demostraciones y pruebas). Guarda copias del agregado. */
public class IncidenteRepositoryMemoria implements IncidenteRepository {

    private final Map<String, Incidente> porId = new ConcurrentHashMap<>();
    private final AtomicInteger secuencia = new AtomicInteger();
    private volatile int fallosPendientes;

    @Override
    public void guardar(Incidente incidente) {
        verificarCaida();
        porId.put(incidente.id(), incidente.copia());
    }

    @Override
    public Optional<Incidente> buscarPorId(String id) {
        verificarCaida();
        return Optional.ofNullable(porId.get(id)).map(Incidente::copia);
    }

    @Override
    public Optional<Incidente> buscarPorCodigo(String codigo) {
        verificarCaida();
        return porId.values().stream().filter(i -> i.codigo().equalsIgnoreCase(codigo)).findFirst().map(Incidente::copia);
    }

    @Override
    public List<Incidente> listar() {
        verificarCaida();
        return porId.values().stream().map(Incidente::copia).toList();
    }

    @Override
    public List<Incidente> listarPorRegistrador(String usuario) {
        verificarCaida();
        return porId.values().stream().filter(i -> i.registradoPor().equals(usuario)).map(Incidente::copia).toList();
    }

    @Override
    public String siguienteCodigo() {
        verificarCaida();
        return String.format("INC-%06d", secuencia.incrementAndGet());
    }

    @Override
    public boolean existeReciente(String fuente, String servicio, LocalDateTime desde) {
        verificarCaida();
        return porId.values().stream().anyMatch(i -> i.fuente().equals(fuente)
                && i.servicioAfectado().equals(servicio) && !i.fechaRegistro().isBefore(desde));
    }

    @Override
    public boolean disponible() {
        return fallosPendientes == 0;
    }

    /** Simula una caída del almacenamiento durante las próximas n operaciones (pruebas de confiabilidad). */
    public void simularCaida(int operaciones) {
        fallosPendientes = operaciones;
    }

    private synchronized void verificarCaida() {
        if (fallosPendientes > 0) {
            fallosPendientes--;
            throw new RepositorioNoDisponibleException("Almacenamiento en memoria simulando caída", null);
        }
    }
}
