package com.vetcare.historia.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Fórmula médica emitida en una consulta (HU-045, HU-046, RN-02).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FormulaMedica {

	private String id;

	private String consultaId;

	private String mascotaId;

	private String mascotaNombre;

	private String veterinarioId;

	private String veterinarioNombre;

	@Builder.Default
	private List<ItemFormula> items = new ArrayList<>();

	private LocalDate fechaEmision;

	private LocalDate vigenteHasta;

	@Builder.Default
	private EstadoFormula estado = EstadoFormula.VIGENTE;

	private String observaciones;

	@Builder.Default
	private boolean publicado = true;
}

