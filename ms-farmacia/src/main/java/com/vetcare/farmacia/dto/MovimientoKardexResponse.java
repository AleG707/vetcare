package com.vetcare.farmacia.dto;

import java.time.LocalDateTime;

import com.vetcare.farmacia.model.MovimientoInventario;
import com.vetcare.farmacia.model.TipoMovimiento;

public record MovimientoKardexResponse(
		String id,
		String medicamentoId,
		String loteId,
		String numeroLote,
		TipoMovimiento tipo,
		int cantidad,
		int saldo,
		String responsable,
		LocalDateTime fecha,
		String referencia) {

	public static MovimientoKardexResponse de(MovimientoInventario m) {
		return new MovimientoKardexResponse(
				m.getId(),
				m.getMedicamentoId(),
				m.getLoteId(),
				m.getNumeroLote(),
				m.getTipo(),
				m.getCantidad(),
				m.getSaldo(),
				m.getResponsable(),
				m.getFecha(),
				m.getReferencia());
	}
}

