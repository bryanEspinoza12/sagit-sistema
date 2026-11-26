package com.sagit.modulo.incidentes.dominio;

import com.sagit.comun.dominio.DatosInvalidosException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Agregado raíz del dominio. Contiene las reglas del ciclo de vida del incidente:
 * ningún adaptador puede cambiar el estado sin pasar por estos métodos.
 */
public class Incidente {

    public static final int MAX_FUENTE = 50;
    public static final int MAX_SERVICIO = 100;
    public static final int MAX_DESCRIPCION = 4000;

    private final String id;
    private final String codigo;
    private final TipoReporte tipo;
    private final String fuente;
    private final String servicioAfectado;
    private final String descripcion;
    private final List<ProblemaComun> problemas;
    private final DetalleComplejo detalle;
    private final String registradoPor;
    private final LocalDateTime fechaRegistro;

    private EstadoIncidente estado;
    private Severidad severidad;
    private String categoria;
    private Diagnostico diagnostico;
    private AccionCorrectiva accion;
    private Decision decision;
    private String resultadoEjecucion;
    private int nivelEscalamiento;
    private String motivoEscalamiento;
    private String solucionAplicada;
    private LocalDateTime fechaResolucion;
    private LocalDateTime fechaActualizacion;

    /** Constructor completo: lo usan la fábrica y los adaptadores de persistencia para reconstruir el agregado. */
    public Incidente(String id, String codigo, TipoReporte tipo, String fuente, String servicioAfectado,
                     String descripcion, List<ProblemaComun> problemas, DetalleComplejo detalle,
                     String registradoPor, LocalDateTime fechaRegistro, EstadoIncidente estado,
                     Severidad severidad, String categoria, Diagnostico diagnostico, AccionCorrectiva accion,
                     Decision decision, String resultadoEjecucion, int nivelEscalamiento,
                     String motivoEscalamiento, String solucionAplicada, LocalDateTime fechaResolucion,
                     LocalDateTime fechaActualizacion) {
        if (id == null || id.isBlank()) {
            throw new DatosInvalidosException("id", "El identificador es obligatorio");
        }
        if (codigo == null || codigo.isBlank()) {
            throw new DatosInvalidosException("codigo", "El código de ticket es obligatorio");
        }
        if (tipo == null || estado == null || fechaRegistro == null) {
            throw new DatosInvalidosException("tipo", "Tipo, estado y fecha de registro son obligatorios");
        }
        this.id = id;
        this.codigo = codigo;
        this.tipo = tipo;
        this.fuente = obligatorio(fuente, "fuente", MAX_FUENTE);
        this.servicioAfectado = obligatorio(servicioAfectado, "servicioAfectado", MAX_SERVICIO);
        this.descripcion = obligatorio(descripcion, "descripcion", MAX_DESCRIPCION);
        this.problemas = problemas == null ? List.of() : List.copyOf(problemas);
        this.detalle = detalle;
        this.registradoPor = obligatorio(registradoPor, "registradoPor", 100);
        this.fechaRegistro = fechaRegistro;
        this.estado = estado;
        this.severidad = severidad;
        this.categoria = categoria;
        this.diagnostico = diagnostico;
        this.accion = accion;
        this.decision = decision;
        this.resultadoEjecucion = resultadoEjecucion;
        this.nivelEscalamiento = nivelEscalamiento;
        this.motivoEscalamiento = motivoEscalamiento;
        this.solucionAplicada = solucionAplicada;
        this.fechaResolucion = fechaResolucion;
        this.fechaActualizacion = fechaActualizacion == null ? fechaRegistro : fechaActualizacion;

        if (tipo == TipoReporte.COMUN && this.problemas.isEmpty()) {
            throw new DatosInvalidosException("problemas", "Marque al menos un problema común");
        }
        if (tipo == TipoReporte.COMPLEJO && detalle == null) {
            throw new DatosInvalidosException("detalle", "El problema complejo requiere el formulario detallado");
        }
    }

    private static String obligatorio(String valor, String campo, int max) {
        if (valor == null || valor.isBlank()) {
            throw new DatosInvalidosException(campo, "El campo " + campo + " es obligatorio");
        }
        String limpio = valor.strip();
        if (limpio.length() > max) {
            throw new DatosInvalidosException(campo, "El campo " + campo + " admite como máximo " + max + " caracteres");
        }
        return limpio;
    }

    // ------------------------------------------------------------------ comportamiento

    private void cambiarEstado(EstadoIncidente destino, LocalDateTime ahora) {
        if (!estado.puedePasarA(destino)) {
            throw new TransicionInvalidaException(codigo, estado, destino);
        }
        estado = destino;
        fechaActualizacion = ahora;
    }

    /** RF02: asigna severidad y categoría. */
    public void clasificar(Severidad nuevaSeveridad, String nuevaCategoria, LocalDateTime ahora) {
        if (nuevaSeveridad == null) {
            throw new DatosInvalidosException("severidad", "La severidad es obligatoria");
        }
        cambiarEstado(EstadoIncidente.CLASIFICADO, ahora);
        severidad = nuevaSeveridad;
        categoria = nuevaCategoria == null || nuevaCategoria.isBlank() ? "General" : nuevaCategoria;
    }

    /** RF03: registra la causa raíz probable. */
    public void registrarDiagnostico(Diagnostico nuevo, LocalDateTime ahora) {
        cambiarEstado(EstadoIncidente.DIAGNOSTICADO, ahora);
        diagnostico = nuevo;
    }

    /** RF04: propone la acción correctiva. Si es crítica, queda esperando aprobación humana (RNF06). */
    public void proponerAccion(AccionCorrectiva propuesta, LocalDateTime ahora) {
        if (estado != EstadoIncidente.DIAGNOSTICADO) {
            throw new TransicionInvalidaException(codigo, estado, EstadoIncidente.PENDIENTE_APROBACION);
        }
        accion = propuesta;
        cambiarEstado(propuesta.requiereAprobacion()
                ? EstadoIncidente.PENDIENTE_APROBACION : EstadoIncidente.EN_EJECUCION, ahora);
    }

    /** RF05: el Administrador de TI aprueba la acción. */
    public void aprobar(Decision d) {
        if (!d.aprobada()) {
            throw new IllegalArgumentException("Use rechazar() para una decisión negativa");
        }
        cambiarEstado(EstadoIncidente.EN_EJECUCION, d.fecha());
        decision = d;
    }

    /** RF05 / HU-05 CA-02: el rechazo exige motivo y escala el incidente al nivel 2. */
    public void rechazar(Decision d) {
        if (d.aprobada()) {
            throw new IllegalArgumentException("Use aprobar() para una decisión positiva");
        }
        if (d.motivo().length() < 5) {
            throw new DatosInvalidosException("motivo", "Indique el motivo del rechazo");
        }
        cambiarEstado(EstadoIncidente.RECHAZADO, d.fecha());
        decision = d;
        escalar(2, "Acción rechazada: " + d.motivo(), d.fecha());
    }

    /** Registra el resultado de la ejecución en la plataforma de TI. */
    public void registrarEjecucion(boolean exitosa, String resultado, LocalDateTime ahora) {
        resultadoEjecucion = resultado;
        if (exitosa) {
            cambiarEstado(EstadoIncidente.EN_VERIFICACION, ahora);
        } else {
            escalar(1, "La ejecución falló: " + resultado, ahora);
        }
    }

    /** RF06: con las métricas normalizadas se cierra; si la falla persiste se escala. */
    public void verificar(boolean metricasNormales, String detalleMetricas, LocalDateTime ahora) {
        if (metricasNormales) {
            cambiarEstado(EstadoIncidente.RESUELTO, ahora);
            solucionAplicada = accion == null ? detalleMetricas : accion.descripcion();
            fechaResolucion = ahora;
        } else {
            escalar(1, "La falla persiste tras la acción: " + detalleMetricas, ahora);
        }
    }

    /** Escala el incidente al personal de soporte (nivel 1) o al administrador (nivel 2). */
    public void escalar(int nivel, String motivo, LocalDateTime ahora) {
        cambiarEstado(EstadoIncidente.ESCALADO, ahora);
        nivelEscalamiento = Math.max(1, Math.min(2, nivel));
        motivoEscalamiento = motivo;
    }

    /** RF06: el personal de TI cierra manualmente un incidente escalado indicando la solución. */
    public void resolverManualmente(String solucion, LocalDateTime ahora) {
        if (solucion == null || solucion.strip().length() < 10) {
            throw new DatosInvalidosException("solucion", "Describa la solución aplicada (mínimo 10 caracteres)");
        }
        cambiarEstado(EstadoIncidente.RESUELTO, ahora);
        solucionAplicada = solucion.strip();
        fechaResolucion = ahora;
    }

    /** Texto que se usa para buscar en la base de conocimiento. */
    public String textoParaDiagnostico() {
        StringBuilder sb = new StringBuilder(servicioAfectado).append(' ').append(descripcion);
        problemas.forEach(p -> sb.append(' ').append(p.descripcion()).append(' ').append(p.categoria()));
        if (detalle != null) {
            sb.append(' ').append(detalle.justificacion()).append(' ').append(detalle.pasosIntentados());
        }
        return sb.toString();
    }

    public Duration tiempoResolucion() {
        return fechaResolucion == null ? null : Duration.between(fechaRegistro, fechaResolucion);
    }

    public String resumenProblemas() {
        return problemas.stream().map(ProblemaComun::descripcion).collect(Collectors.joining("; "));
    }

    /** Copia independiente (los repositorios en memoria guardan copias para evitar efectos laterales). */
    public Incidente copia() {
        return new Incidente(id, codigo, tipo, fuente, servicioAfectado, descripcion, new ArrayList<>(problemas),
                detalle, registradoPor, fechaRegistro, estado, severidad, categoria, diagnostico, accion,
                decision, resultadoEjecucion, nivelEscalamiento, motivoEscalamiento, solucionAplicada,
                fechaResolucion, fechaActualizacion);
    }

    // ------------------------------------------------------------------ consultas

    public String id() { return id; }
    public String codigo() { return codigo; }
    public TipoReporte tipo() { return tipo; }
    public String fuente() { return fuente; }
    public String servicioAfectado() { return servicioAfectado; }
    public String descripcion() { return descripcion; }
    public List<ProblemaComun> problemas() { return problemas; }
    public DetalleComplejo detalle() { return detalle; }
    public String registradoPor() { return registradoPor; }
    public LocalDateTime fechaRegistro() { return fechaRegistro; }
    public EstadoIncidente estado() { return estado; }
    public Severidad severidad() { return severidad; }
    public String categoria() { return categoria; }
    public Diagnostico diagnostico() { return diagnostico; }
    public AccionCorrectiva accion() { return accion; }
    public Decision decision() { return decision; }
    public String resultadoEjecucion() { return resultadoEjecucion; }
    public int nivelEscalamiento() { return nivelEscalamiento; }
    public String motivoEscalamiento() { return motivoEscalamiento; }
    public String solucionAplicada() { return solucionAplicada; }
    public LocalDateTime fechaResolucion() { return fechaResolucion; }
    public LocalDateTime fechaActualizacion() { return fechaActualizacion; }
}
