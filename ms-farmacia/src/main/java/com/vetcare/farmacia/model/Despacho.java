package com.vetcare.farmacia.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Despacho de medicamentos respaldado por una fórmula vigente (HU-053, RN-02, RN-04).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "despachos")
public class Despacho {

	@Id
	private String id;

	@Indexed
	private String formulaId;

	@Indexed
	private String mascotaId;

	private String mascotaNombre;

	@Builder.Default
	private List<ItemDespacho> items = new ArrayList<>();

	private LocalDateTime fecha;

	private String responsable;

	@Builder.Default
	@Indexed
	private boolean facturado = false;

	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class ItemDespacho {

		private String medicamentoId;

		private String medicamentoNombre;

		private String loteId;

		private String numeroLote;

		private int cantidad;

		private BigDecimal precioUnitario;

		private BigDecimal subtotal;
	}
}

