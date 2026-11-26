package com.sagit.comun.adaptador.entrada.gui;

import com.sagit.modulo.incidentes.puerto.entrada.AprobacionUseCase;
import com.sagit.modulo.incidentes.puerto.entrada.AtencionIncidenteUseCase;
import com.sagit.modulo.incidentes.puerto.entrada.ChatbotUseCase;
import com.sagit.modulo.incidentes.puerto.entrada.ConsultaIncidentesUseCase;
import com.sagit.modulo.incidentes.puerto.entrada.RegistrarIncidenteUseCase;
import com.sagit.modulo.usuarios.puerto.entrada.AutenticacionUseCase;
import com.sagit.modulo.usuarios.puerto.entrada.GestionUsuariosUseCase;


/** La interfaz gráfica solo conoce los PUERTOS DE ENTRADA del núcleo (nunca repositorios ni adaptadores). */
public record PuertosGui(AutenticacionUseCase autenticacion, GestionUsuariosUseCase usuarios,
                         RegistrarIncidenteUseCase registro, AprobacionUseCase aprobacion,
                         AtencionIncidenteUseCase atencion, ConsultaIncidentesUseCase consulta,
                         ChatbotUseCase chatbot) {
}
