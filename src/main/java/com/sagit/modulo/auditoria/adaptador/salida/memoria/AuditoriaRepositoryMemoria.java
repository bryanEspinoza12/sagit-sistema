package com.sagit.modulo.auditoria.adaptador.salida.memoria;

import com.sagit.modulo.auditoria.dominio.EventoAuditoria;
import com.sagit.modulo.auditoria.puerto.salida.AuditoriaRepository;

import java.util.ArrayList;
import java.util.List;

/** Auditoría en memoria (solo se agregan registros, nunca se modifican). */
public class AuditoriaRepositoryMemoria implements AuditoriaRepository {

    private final List<EventoAuditoria> eventos = new ArrayList<>();

    @Override
    public synchronized void registrar(EventoAuditoria evento) {
        eventos.add(evento);
    }

    @Override
    public synchronized List<EventoAuditoria> porIncidente(String codigo) {
        return eventos.stream().filter(e -> e.codigoIncidente().equals(codigo)).toList();
    }

    @Override
    public synchronized List<EventoAuditoria> recientes(int limite) {
        List<EventoAuditoria> copia = new ArrayList<>(eventos.subList(Math.max(0, eventos.size() - limite), eventos.size()));
        java.util.Collections.reverse(copia);
        return copia;
    }
}
