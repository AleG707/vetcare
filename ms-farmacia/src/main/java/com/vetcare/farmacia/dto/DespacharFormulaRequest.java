package com.vetcare.farmacia.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/**
 * Solicitud de despacho de medicamentos respaldado por una fórmula vigente (HU-053, RN-02, RN-04).
 * Si {@code items} viene vacío o nulo, despacha todas las cantidades pendientes de la fórmula.
 */
public record DespacharFormulaRequest(
		@NotBlank(message = "es obligatorio")
		String formulaId,

		@Valid
		List<ItemDespachoRequest> items) {

	public record ItemDespachoRequest(
			@NotBlank(message = "es obligatorio")
			String medicamentoId,

			@Positive(message = "debe ser mayor a cero")
			int cantidad) {
	}
}

