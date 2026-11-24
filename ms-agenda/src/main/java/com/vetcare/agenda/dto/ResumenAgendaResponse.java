package com.vetcare.agenda.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Reporte de ocupación de cupos por veterinario (HU-073) y resumen para el tablero del administrador (HU-072).
 */
public record ResumenAgendaResponse(
		LocalDate desde,
		LocalDate hasta,
		long totalCitasPeriodo,
		long citasAtendidas,
		long citasEnEspera,
		long citasCanceladas,
		long serviciosPeluqueria,
		List<OcupacionVeterinario> ocupacionPorVeterinario) {

	public record OcupacionVeterinario(
			String veterinarioId,
			String veterinarioNombre,
			int cuposDiarios,
			long cuposUsados,
			double porcentajeOcupacion) {
	}
}

