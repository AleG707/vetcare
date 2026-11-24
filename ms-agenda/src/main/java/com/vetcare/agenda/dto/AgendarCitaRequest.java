package com.vetcare.agenda.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import com.vetcare.agenda.model.TipoCita;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Solicitud para agendar una cita médica o de peluquería (HU-022, HU-024, HU-028).
 */
public record AgendarCitaRequest(
		@NotBlank(message = "es obligatorio")
		String mascotaId,

		String veterinarioId,

		@NotNull(message = "es obligatoria")
		LocalDate fecha,

		@NotNull(message = "es obligatoria")
		LocalTime hora,

		@NotBlank(message = "es obligatorio")
		String motivo,

		TipoCita tipo) {
}

