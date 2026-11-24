package com.vetcare.historia.dto;

import java.time.LocalDate;
import java.util.List;

import com.vetcare.historia.model.EstadoFormula;
import com.vetcare.historia.model.ItemFormula;

/**
 * Respuesta de vigencia y cantidades pendientes de una fórmula médica (HU-046, RN-02).
 */
public record VigenciaFormulaResponse(
		String formulaId,
		String consultaId,
		String mascotaId,
		String mascotaNombre,
		boolean vigente,
		EstadoFormula estado,
		String motivoNoVigente,
		LocalDate fechaEmision,
		LocalDate vigenteHasta,
		List<ItemFormula> items) {
}

