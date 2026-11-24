package com.vetcare.pacientes.model;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Registro histórico de cambio de propietario de una mascota (HU-018).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CambioPropietario {

	private String propietarioAnteriorId;

	private String propietarioAnteriorNombre;

	private String propietarioNuevoId;

	private LocalDateTime fechaCambio;

	private String observacion;
}

