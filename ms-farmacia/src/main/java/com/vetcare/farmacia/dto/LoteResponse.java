package com.vetcare.farmacia.dto;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import com.vetcare.farmacia.model.Lote;

public record LoteResponse(
		String id,
		String medicamentoId,
		String medicamentoNombre,
		String numeroLote,
		int cantidad,
		LocalDate fechaVencimiento,
		long diasParaVencer) {

	public static LoteResponse de(Lote l) {
		long dias = l.getFechaVencimiento() != null
				? ChronoUnit.DAYS.between(LocalDate.now(), l.getFechaVencimiento())
				: 0;
		return new LoteResponse(
				l.getId(),
				l.getMedicamentoId(),
				l.getMedicamentoNombre(),
				l.getNumeroLote(),
				l.getCantidad(),
				l.getFechaVencimiento(),
				dias);
	}
}

