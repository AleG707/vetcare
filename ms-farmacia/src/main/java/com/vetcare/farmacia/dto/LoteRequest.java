package com.vetcare.farmacia.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Registro de lote con fecha de vencimiento (HU-052, RN-04).
 */
public record LoteRequest(
		@NotBlank(message = "es obligatorio")
		String numeroLote,

		@Positive(message = "debe ser mayor a cero")
		int cantidad,

		@NotNull(message = "es obligatoria")
		LocalDate fechaVencimiento) {
}

