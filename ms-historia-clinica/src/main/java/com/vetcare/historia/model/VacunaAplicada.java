package com.vetcare.historia.model;

import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Dosis de vacuna aplicada y fecha calculada de la siguiente dosis (HU-037, RN-01).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VacunaAplicada {

	private String id;

	private String vacuna;

	private int dosis;

	private String lote;

	private LocalDate fechaAplicacion;

	private LocalDate proximaDosis;

	private String veterinarioId;

	private String veterinarioNombre;
}

