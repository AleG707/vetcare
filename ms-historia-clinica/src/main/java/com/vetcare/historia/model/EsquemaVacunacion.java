package com.vetcare.historia.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Esquema de vacunación por especie (HU-036, RN-01).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "esquemas_vacunacion")
@CompoundIndex(name = "idx_especie_vacuna", def = "{'especie': 1, 'vacuna': 1}", unique = true)
public class EsquemaVacunacion {

	@Id
	private String id;

	private String especie;

	private String vacuna;

	private int numeroDosis;

	private int intervaloDias;
}

