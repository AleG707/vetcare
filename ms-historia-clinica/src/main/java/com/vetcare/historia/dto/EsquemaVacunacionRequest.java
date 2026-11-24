package com.vetcare.historia.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/**
 * Definición de esquema de vacunación por especie (HU-036, RN-01).
 */
public record EsquemaVacunacionRequest(
		@NotBlank(message = "es obligatoria")
		String especie,

		@NotBlank(message = "es obligatoria")
		String vacuna,

		@Positive(message = "debe ser mayor a cero")
		int numeroDosis,

		@Positive(message = "debe ser mayor a cero")
		int intervaloDias) {
}

