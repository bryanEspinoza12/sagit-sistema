package com.sagit.modulo.incidentes.puerto.salida;

import com.sagit.modulo.incidentes.dominio.Incidente;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Persistencia de incidentes. Lanza RepositorioNoDisponibleException si el almacenamiento no responde. */
public interface IncidenteRepository {

    /** Inserta o actualiza el incidente. */
    void guardar(Incidente incidente);

    Optional<Incidente> buscarPorId(String id);

    Optional<Incidente> buscarPorCodigo(String codigo);

    List<Incidente> listar();

    List<Incidente> listarPorRegistrador(String usuario);

    /** Genera el siguiente código de ticket legible (INC-000001). */
    String siguienteCodigo();

    boolean existeReciente(String fuente, String servicioAfectado, LocalDateTime desde);

    boolean disponible();
}
