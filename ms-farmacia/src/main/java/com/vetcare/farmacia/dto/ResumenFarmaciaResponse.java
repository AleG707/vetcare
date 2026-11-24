package com.vetcare.farmacia.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Resumen de farmacia para el tablero del administrador (HU-072).
 */
public record ResumenFarmaciaResponse(
		LocalDate desde,
		LocalDate hasta,
		long despachosPeriodo,
		BigDecimal valorDespachosPeriodo,
		long medicamentosEnAlertaStock,
		long lotesPorVencer30Dias,
		List<MedicamentoResponse> alertasStock) {
}

