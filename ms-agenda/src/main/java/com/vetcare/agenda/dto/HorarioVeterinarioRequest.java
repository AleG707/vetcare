package com.vetcare.agenda.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

import com.vetcare.agenda.model.TipoCita;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Configuración del horario y cupos diarios de un veterinario o de peluquería (HU-021, RN-03).
 */
public record HorarioVeterinarioRequest(
		String veterinarioNombre,

		@NotEmpty(message = "debe incluir al menos un día")
		List<DayOfWeek> diasSemana,

		@NotNull(message = "es obligatoria")
		LocalTime horaInicio,

		@NotNull(message = "es obligatoria")
		LocalTime horaFin,

		@Positive(message = "debe ser mayor a cero")
		int duracionCitaMin,

		@Positive(message = "debe ser mayor a cero")
		int cuposDiarios,

		TipoCita tipo) {
}

