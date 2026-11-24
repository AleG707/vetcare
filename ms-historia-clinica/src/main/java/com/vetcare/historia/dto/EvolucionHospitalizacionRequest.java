package com.vetcare.historia.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Registro de evolución y medicamentos administrados durante la hospitalización (HU-048).
 */
public record EvolucionHospitalizacionRequest(
		Double temperatura,

		String signos,

		String medicamentosAdministrados,

		@NotBlank(message = "son obligatorias")
		String observaciones) {
}

