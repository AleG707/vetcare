package com.vetcare.historia.model;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Registro de evolución y medicamentos administrados durante la hospitalización (HU-048).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EvolucionHospitalizacion {

	private String id;

	private LocalDateTime fecha;

	private Double temperatura;

	private String signos;

	private String medicamentosAdministrados;

	private String observaciones;

	private String responsable;
}

