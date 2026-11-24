package com.vetcare.historia.model;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Orden de examen de laboratorio vinculada a una consulta (HU-041 a HU-044).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrdenLaboratorio {

	private String id;

	private String consultaId;

	private String mascotaId;

	private String mascotaNombre;

	private String examen;

	@Builder.Default
	private PrioridadOrden prioridad = PrioridadOrden.NORMAL;

	@Builder.Default
	private EstadoOrdenLaboratorio estado = EstadoOrdenLaboratorio.PENDIENTE;

	private String resultado;

	private LocalDateTime fechaSolicitud;

	private LocalDateTime fechaResultado;

	private String responsable;

	@Builder.Default
	private boolean publicado = true;

	@Builder.Default
	private boolean facturado = false;
}

