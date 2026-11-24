package com.vetcare.agenda.model;

import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Documento de cita de consulta o servicio de peluquería (HU-022 a HU-029, RN-03).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "citas")
public class Cita {

	@Id
	private String id;

	@Indexed
	private String mascotaId;

	private String mascotaNombre;

	private String mascotaCodigo;

	@Indexed
	private String propietarioId;

	private String propietarioNombre;

	private String propietarioCorreo;

	@Indexed
	private String veterinarioId;

	private String veterinarioNombre;

	@Indexed
	private LocalDate fecha;

	private LocalTime hora;

	private String motivo;

	@Builder.Default
	@Indexed
	private TipoCita tipo = TipoCita.CONSULTA;

	@Builder.Default
	@Indexed
	private EstadoCita estado = EstadoCita.CONFIRMADA;

	private LocalTime horaLlegada;

	private String motivoCancelacion;

	private String observaciones;

	@Builder.Default
	private boolean recordatorioEnviado = false;

	@Builder.Default
	private boolean facturado = false;
}

