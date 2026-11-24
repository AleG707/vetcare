package com.vetcare.historia.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Estancia hospitalaria embebida en la historia clínica (HU-047 a HU-049).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Hospitalizacion {

	private String id;

	private String mascotaId;

	private String mascotaNombre;

	private String motivo;

	private String cubiculo;

	private String veterinarioId;

	private String veterinarioNombre;

	private LocalDateTime fechaIngreso;

	private LocalDateTime fechaAlta;

	@Builder.Default
	private List<EvolucionHospitalizacion> evoluciones = new ArrayList<>();

	@Builder.Default
	private EstadoHospitalizacion estado = EstadoHospitalizacion.ACTIVA;

	private int dias;

	private String observacionesAlta;

	@Builder.Default
	private boolean facturado = false;
}

