package com.vetcare.farmacia.model;

import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Movimiento de inventario / kardex de un medicamento (HU-055, RN-04).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "movimientos_inventario")
public class MovimientoInventario {

	@Id
	private String id;

	@Indexed
	private String medicamentoId;

	private String loteId;

	private String numeroLote;

	private TipoMovimiento tipo;

	private int cantidad;

	private int saldo;

	private String responsable;

	@Indexed
	private LocalDateTime fecha;

	private String referencia;
}

