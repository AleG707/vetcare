package com.vetcare.historia.dto;

import com.vetcare.historia.model.PrioridadOrden;

import jakarta.validation.constraints.NotBlank;

/**
 * Creación de orden de laboratorio desde la consulta (HU-041).
 */
public record OrdenLaboratorioRequest(
		@NotBlank(message = "es obligatorio")
		String examen,

		PrioridadOrden prioridad) {
}

