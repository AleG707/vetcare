package com.vetcare.historia.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Registro del resultado de un examen de laboratorio (HU-043).
 */
public record ResultadoLaboratorioRequest(
		@NotBlank(message = "es obligatorio")
		String resultado,

		Boolean publicado) {
}

