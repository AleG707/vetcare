package com.vetcare.historia.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;

/**
 * Emisión de fórmula médica en una consulta (HU-045, RN-02).
 */
public record EmitirFormulaRequest(
		@NotEmpty(message = "debe incluir al menos un medicamento")
		@Valid
		List<ItemFormulaRequest> items,

		Integer vigenciaDias,

		Boolean confirmarAlergia,

		String observaciones,

		Boolean publicado) {

	public record ItemFormulaRequest(
			@NotBlank(message = "es obligatorio")
			String medicamentoId,

			@NotBlank(message = "es obligatorio")
			String nombre,

			@NotBlank(message = "es obligatoria")
			String dosis,

			@NotBlank(message = "es obligatoria")
			String frecuencia,

			@Positive(message = "debe ser mayor a cero")
			int duracionDias,

			@Positive(message = "debe ser mayor a cero")
			int cantidad) {
	}
}

