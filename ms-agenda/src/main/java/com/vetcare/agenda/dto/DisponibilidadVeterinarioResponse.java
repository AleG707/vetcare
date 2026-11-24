package com.vetcare.agenda.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import com.vetcare.agenda.model.TipoCita;

/**
 * Disponibilidad de un veterinario o área en una fecha (HU-023, RN-03).
 */
public record DisponibilidadVeterinarioResponse(
		String veterinarioId,
		String veterinarioNombre,
		LocalDate fecha,
		TipoCita tipo,
		boolean atiendeEseDia,
		int cuposMaximos,
		int cuposUsados,
		int cuposRestantes,
		List<LocalTime> franjasLibres,
		List<LocalTime> franjasOcupadas) {
}

