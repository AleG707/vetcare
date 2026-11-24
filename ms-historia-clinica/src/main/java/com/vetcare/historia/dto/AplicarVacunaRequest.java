package com.vetcare.historia.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/**
 * Aplicación de dosis de vacuna (HU-037, RN-01).
 */
public record AplicarVacunaRequest(
		@NotBlank(message = "es obligatoria")
		String vacuna,

		@Positive(message = "debe ser mayor a cero")
		int dosis,

		@NotBlank(message = "es obligatorio")
		String lote,

		LocalDate fechaAplicacion) {
}

