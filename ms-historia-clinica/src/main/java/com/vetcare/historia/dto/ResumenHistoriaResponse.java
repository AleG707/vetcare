package com.vetcare.historia.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Resumen clínico para el tablero del administrador (HU-072).
 */
public record ResumenHistoriaResponse(
		LocalDate desde,
		LocalDate hasta,
		long consultasPeriodo,
		long consultasAbiertas,
		long consultasCerradas,
		long hospitalizacionesActivas,
		long ordenesPendientes,
		List<String> cubiculosLibres,
		List<String> cubiculosOcupados) {
}

