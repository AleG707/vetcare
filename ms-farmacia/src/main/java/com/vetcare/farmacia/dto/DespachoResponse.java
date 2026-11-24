package com.vetcare.farmacia.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.vetcare.farmacia.model.Despacho;
import com.vetcare.farmacia.model.Despacho.ItemDespacho;

public record DespachoResponse(
		String id,
		String formulaId,
		String mascotaId,
		String mascotaNombre,
		List<ItemDespacho> items,
		BigDecimal total,
		LocalDateTime fecha,
		String responsable,
		boolean facturado) {

	public static DespachoResponse de(Despacho d) {
		BigDecimal total = d.getItems() == null ? BigDecimal.ZERO
				: d.getItems().stream()
						.map(i -> i.getSubtotal() != null ? i.getSubtotal() : BigDecimal.ZERO)
						.reduce(BigDecimal.ZERO, BigDecimal::add);
		return new DespachoResponse(
				d.getId(),
				d.getFormulaId(),
				d.getMascotaId(),
				d.getMascotaNombre(),
				d.getItems() != null ? d.getItems() : List.of(),
				total,
				d.getFecha(),
				d.getResponsable(),
				d.isFacturado());
	}
}

