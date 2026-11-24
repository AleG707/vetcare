package com.vetcare.pacientes.dto;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;

/**
 * Datos para registrar o editar una mascota (HU-012).
 */
public record MascotaRequest(
		@NotBlank(message = "es obligatorio")
		String nombre,

		@NotBlank(message = "es obligatoria")
		String especie,

		@NotBlank(message = "es obligatoria")
		String raza,

		@NotBlank(message = "es obligatorio")
		String sexo,

		@NotNull(message = "es obligatoria")
		@PastOrPresent(message = "no puede ser una fecha futura")
		LocalDate fechaNacimiento,

		@NotNull(message = "es obligatorio")
		@Positive(message = "debe ser mayor a cero")
		Double pesoKg,

		@NotBlank(message = "es obligatorio")
		String propietarioId,

		List<String> alergias,

		List<String> condicionesCronicas) {
}

