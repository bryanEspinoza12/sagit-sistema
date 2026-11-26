package com.sagit.modulo.ia.aplicacion;

import com.sagit.modulo.ia.puerto.salida.BaseConocimiento.Coincidencia;

import com.sagit.comun.dominio.EventoDominio;
import com.sagit.comun.puerto.entrada.ManejadorEventos;
import com.sagit.comun.puerto.salida.PublicadorEventos;
import com.sagit.modulo.auditoria.aplicacion.Auditor;
import com.sagit.modulo.ia.dominio.ArticuloConocimiento;
import com.sagit.modulo.ia.puerto.salida.BaseConocimiento;
import com.sagit.modulo.incidentes.dominio.AccionCorrectiva;
import com.sagit.modulo.incidentes.dominio.Diagnostico;
import com.sagit.modulo.incidentes.dominio.EstadoIncidente;
import com.sagit.modulo.incidentes.dominio.Incidente;
import com.sagit.modulo.incidentes.dominio.PoliticaAprobacion;
import com.sagit.modulo.incidentes.puerto.salida.IncidenteRepository;
import com.sagit.modulo.usuarios.dominio.Actor;
import com.sagit.modulo.usuarios.dominio.Rol;

import java.util.List;

/**
 * Agente de diagnóstico RAG (RF03) y recomendación (RF04): reacciona a IncidenteClasificado.
 * Si la confianza es baja, escala al personal de soporte en lugar de proponer una acción.
 */
public class AgenteDiagnostico implements ManejadorEventos {

    private final IncidenteRepository repositorio;
    private final BaseConocimiento conocimiento;
    private final PublicadorEventos eventos;
    private final Auditor auditor;
    private final PoliticaAprobacion politica = new PoliticaAprobacion();
    private final double umbralConfianza;

    public AgenteDiagnostico(IncidenteRepository repositorio, BaseConocimiento conocimiento,
                             PublicadorEventos eventos, Auditor auditor, double umbralConfianza) {
        this.repositorio = repositorio;
        this.conocimiento = conocimiento;
        this.eventos = eventos;
        this.auditor = auditor;
        this.umbralConfianza = umbralConfianza;
    }

    @Override
    public boolean atiende(EventoDominio evento) {
        return evento instanceof EventoDominio.IncidenteClasificado;
    }

    @Override
    public void manejar(EventoDominio evento) {
        Incidente i = repositorio.buscarPorId(evento.idIncidente()).orElse(null);
        if (i == null || i.estado() != EstadoIncidente.CLASIFICADO) {
            return;
        }
        List<Coincidencia> encontrados = conocimiento.buscar(i.textoParaDiagnostico(), 3);
        if (encontrados.isEmpty() || encontrados.get(0).similitud() < umbralConfianza) {
            i.escalar(1, "Sin coincidencias suficientes en la base de conocimiento", auditor.ahora());
            repositorio.guardar(i);
            auditor.registrar(Actor.SISTEMA, "ESCALAMIENTO", i.codigo(), i.motivoEscalamiento());
            auditor.notificarRol(Rol.SOPORTE_TI, i.codigo(), "Incidente " + i.codigo() + " requiere diagnóstico manual");
            return;
        }
        ArticuloConocimiento top = encontrados.get(0).articulo();
        Diagnostico d = new Diagnostico(top.causa(), Math.min(1.0, encontrados.get(0).similitud()),
                encontrados.stream().map(c -> c.articulo().id() + " " + c.articulo().titulo()).toList(), auditor.ahora());
        i.registrarDiagnostico(d, auditor.ahora());
        auditor.registrar(Actor.SISTEMA, "DIAGNOSTICO", i.codigo(),
                d.causaRaiz() + " (confianza " + d.confianzaPorcentaje() + " %)");

        boolean requiere = politica.requiereAprobacion(i.severidad(), top.riesgo());
        AccionCorrectiva accion = new AccionCorrectiva(top.solucion(), top.comando(), top.riesgo(), requiere);
        i.proponerAccion(accion, auditor.ahora());
        repositorio.guardar(i);
        auditor.registrar(Actor.SISTEMA, "RECOMENDACION", i.codigo(),
                accion.descripcion() + (requiere ? " [requiere aprobación]" : " [ejecución automática]"));

        if (requiere) {
            auditor.notificarRol(Rol.ADMINISTRADOR_TI, i.codigo(),
                    "El incidente " + i.codigo() + " (" + i.severidad().etiqueta() + ") espera su aprobación");
        } else {
            eventos.publicar(new EventoDominio.AccionAutorizada(i.id()));
        }
    }
}
