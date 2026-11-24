package com.vetcare.historia.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Consulta médica embebida en la historia clínica de la mascota (HU-031 a HU-035).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConsultaMedica {

	private String id;

	private String citaId;

	private String mascotaId;

	private String mascotaNombre;

	private String veterinarioId;

	private String veterinarioNombre;

	private LocalDateTime fecha;

	private SignosVitales signosVitales;

	private String anamnesis;

	private String examenFisico;

	private String diagnostico;

	private String plan;

	@Builder.Default
	private EstadoConsulta estado = EstadoConsulta.ABIERTA;

	@Builder.Default
	private boolean facturado = false;

	@Builder.Default
	private List<NotaAclaratoria> notasAclaratorias = new ArrayList<>();

	@Builder.Default
	private List<OrdenLaboratorio> ordenesLaboratorio = new ArrayList<>();

	@Builder.Default
	private List<FormulaMedica> formulas = new ArrayList<>();
}

