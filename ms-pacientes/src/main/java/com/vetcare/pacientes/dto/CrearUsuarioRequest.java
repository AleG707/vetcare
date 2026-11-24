package com.vetcare.pacientes.dto;

import com.vetcare.common.security.Rol;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Creación de usuario del personal (HU-001).
 */
public record CrearUsuarioRequest(
		@NotBlank(message = "es obligatorio")
		String nombre,

		@NotBlank(message = "es obligatorio")
		@Email(message = "debe tener un formato válido")
		String correo,

		@NotBlank(message = "es obligatoria")
		@Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,}$",
				message = "La contraseña debe tener mínimo 8 caracteres e incluir letras y números")
		String contrasena,

		@NotNull(message = "es obligatorio")
		Rol rol,

		String propietarioId,

		String proveedorId) {
}

