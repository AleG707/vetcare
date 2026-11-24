package com.vetcare.historia.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Registro de signos vitales antes o durante la consulta (HU-032).
 */
public record SignosVitalesRequest(
		@NotNull(message = "es obligatorio")
		@Positive(message = "debe ser mayor a cero")
		Double pesoKg,

		@NotNull(message = "es obligatoria")
		Double temperatura,

		Integer frecuenciaCardiaca,

		Integer frecuenciaRespiratoria) {
}

