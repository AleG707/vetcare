package com.vetcare.pacientes.dto;

import com.vetcare.pacientes.model.EstadoMascota;

import jakarta.validation.constraints.NotNull;

/**
 * Cambio de estado de una mascota: ACTIVA, INACTIVA o FALLECIDA (HU-017).
 */
public record EstadoMascotaRequest(
		@NotNull(message = "es obligatorio")
		EstadoMascota estado,

		String motivo) {
}

