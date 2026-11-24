package com.vetcare.historia.dto;

import jakarta.validation.constraints.NotBlank;

public record AbrirConsultaRequest(
		@NotBlank(message = "es obligatorio")
		String citaId) {
}

