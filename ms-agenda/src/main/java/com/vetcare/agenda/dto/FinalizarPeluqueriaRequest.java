package com.vetcare.agenda.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Registro del servicio de peluquería finalizado con observaciones (HU-029).
 */
public record FinalizarPeluqueriaRequest(
		@NotBlank(message = "son obligatorias")
		String observaciones) {
}

