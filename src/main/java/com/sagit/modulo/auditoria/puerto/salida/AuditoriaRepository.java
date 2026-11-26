package com.sagit.modulo.auditoria.puerto.salida;

import com.sagit.modulo.auditoria.dominio.EventoAuditoria;

import java.util.List;

/** Registro de auditoría inmutable (RNF05). */
public interface AuditoriaRepository {

    void registrar(EventoAuditoria evento);

    List<EventoAuditoria> porIncidente(String codigo);

    List<EventoAuditoria> recientes(int limite);
}
