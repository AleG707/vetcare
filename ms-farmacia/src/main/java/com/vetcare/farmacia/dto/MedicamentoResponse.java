package com.vetcare.farmacia.dto;

import java.math.BigDecimal;
import java.util.List;

import com.vetcare.farmacia.model.Lote;
import com.vetcare.farmacia.model.Medicamento;

public record MedicamentoResponse(
		String id,
		String codigo,
		String nombre,
		String presentacion,
		BigDecimal precio,
		int stockMinimo,
		int stockTotal,
		boolean alertaStock,
		int cantidadSugeridaCompra,
		List<LoteResponse> lotes) {

	public static MedicamentoResponse de(Medicamento m, List<Lote> lotes) {
		boolean alerta = m.enAlertaStock();
		int sugerida = alerta ? Math.max(m.getStockMinimo(), (m.getStockMinimo() * 2) - m.getStockTotal()) : 0;
		List<LoteResponse> lotesDto = lotes == null ? List.of()
				: lotes.stream().map(LoteResponse::de).toList();
		return new MedicamentoResponse(
				m.getId(),
				m.getCodigo(),
				m.getNombre(),
				m.getPresentacion(),
				m.getPrecio(),
				m.getStockMinimo(),
				m.getStockTotal(),
				alerta,
				sugerida,
				lotesDto);
	}
}

