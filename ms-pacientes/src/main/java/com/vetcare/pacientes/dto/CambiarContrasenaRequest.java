package com.vetcare.pacientes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Solicitud de cambio de contraseña (HU-005): mínimo 8 caracteres con letras y números.
 */
public record CambiarContrasenaRequest(
		@NotBlank(message = "es obligatoria")
		String contrasenaActual,

		@NotBlank(message = "es obligatoria")
		@Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,}$",
				message = "La contraseña debe tener mínimo 8 caracteres e incluir letras y números")
		String contrasenaNueva) {
}

