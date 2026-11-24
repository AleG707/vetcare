package com.vetcare.historia.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;

/**
 * Notificación desde ms-farmacia para descontar las cantidades despachadas de una fórmula (HU-053, RN-02).
 */
public record DespachoFormulaRequest(
		@NotEmpty(message = "debe incluir los medicamentos despachados")
		@Valid
		List<ItemDespachado> items) {

	public record ItemDespachado(
			@NotBlank(message = "es obligatorio")
			String medicamentoId,

			@Positive(message = "debe ser mayor a cero")
			int cantidad) {
	}
}

