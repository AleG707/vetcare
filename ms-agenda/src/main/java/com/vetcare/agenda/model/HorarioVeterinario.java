package com.vetcare.agenda.model;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Horario y cupos diarios por veterinario o área de peluquería (HU-021, HU-028, RN-03).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "horarios_veterinario")
public class HorarioVeterinario {

	@Id
	private String id;

	@Indexed(unique = true)
	private String veterinarioId;

	private String veterinarioNombre;

	@Builder.Default
	private List<DayOfWeek> diasSemana = new ArrayList<>();

	private LocalTime horaInicio;

	private LocalTime horaFin;

	private int duracionCitaMin;

	private int cuposDiarios;

	@Builder.Default
	private TipoCita tipo = TipoCita.CONSULTA;
}

