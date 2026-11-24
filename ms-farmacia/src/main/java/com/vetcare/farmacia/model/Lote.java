package com.vetcare.farmacia.model;

import java.time.LocalDate;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Lote de medicamento con fecha de vencimiento para despacho FEFO (HU-052, HU-053, HU-056, RN-04).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "lotes")
public class Lote {

	@Id
	private String id;

	@Indexed
	private String medicamentoId;

	private String medicamentoNombre;

	private String numeroLote;

	private int cantidad;

	@Indexed
	private LocalDate fechaVencimiento;
}

