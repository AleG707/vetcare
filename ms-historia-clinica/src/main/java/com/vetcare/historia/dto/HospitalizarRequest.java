package com.vetcare.historia.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Orden de hospitalización con motivo y cubículo (HU-047).
 */
public record HospitalizarRequest(
		@NotBlank(message = "es obligatorio")
		String mascotaId,

		@NotBlank(message = "es obligatorio")
		String motivo,

		String cubiculo) {
}

