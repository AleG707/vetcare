package com.vetcare.pacientes.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Datos para registrar o actualizar un propietario (HU-011, HU-014).
 */
public record PropietarioRequest(
		@NotBlank(message = "es obligatorio")
		String documento,

		@NotBlank(message = "es obligatorio")
		String nombre,

		@NotBlank(message = "es obligatorio")
		@Pattern(regexp = "^[0-9+\\-\\s]{7,20}$", message = "debe tener un formato válido")
		String telefono,

		@NotBlank(message = "es obligatorio")
		@Email(message = "debe tener un formato válido")
		String correo,

		@NotBlank(message = "es obligatoria")
		String direccion) {
}

