package com.vetcare.historia.model;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Signos vitales registrados antes o durante la consulta (HU-032).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SignosVitales {

	private Double pesoKg;

	private Double temperatura;

	private Integer frecuenciaCardiaca;

	private Integer frecuenciaRespiratoria;

	private String responsable;

	private LocalDateTime fechaRegistro;
}

