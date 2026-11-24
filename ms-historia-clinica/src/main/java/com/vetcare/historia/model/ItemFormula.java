package com.vetcare.historia.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Medicamento formulado dentro de una fórmula médica (HU-045, HU-046, RN-02).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ItemFormula {

	private String medicamentoId;

	private String nombre;

	private String dosis;

	private String frecuencia;

	private int duracionDias;

	private int cantidad;

	@Builder.Default
	private int cantidadDespachada = 0;

	public int cantidadPendiente() {
		return Math.max(0, cantidad - cantidadDespachada);
	}
}

