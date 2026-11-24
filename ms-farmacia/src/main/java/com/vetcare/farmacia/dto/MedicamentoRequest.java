package com.vetcare.farmacia.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Registro de medicamento o insumo en catálogo (HU-051, RN-04).
 */
public record MedicamentoRequest(
		@NotBlank(message = "es obligatorio")
		String codigo,

		@NotBlank(message = "es obligatorio")
		String nombre,

		@NotBlank(message = "es obligatoria")
		String presentacion,

		@NotNull(message = "es obligatorio")
		@PositiveOrZero(message = "no puede ser negativo")
		BigDecimal precio,

		@PositiveOrZero(message = "no puede ser negativo")
		int stockMinimo) {
}

