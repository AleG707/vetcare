package com.vetcare.farmacia.model;

import java.math.BigDecimal;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Medicamento o insumo del catálogo de farmacia (HU-051, HU-054, RN-04).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "medicamentos")
public class Medicamento {

	@Id
	private String id;

	@Indexed(unique = true)
	private String codigo;

	@Indexed
	private String nombre;

	private String presentacion;

	private BigDecimal precio;

	private int stockMinimo;

	private int stockTotal;

	public boolean enAlertaStock() {
		return stockTotal <= stockMinimo;
	}
}

