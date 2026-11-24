package com.vetcare.agenda.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

import com.vetcare.agenda.model.HorarioVeterinario;
import com.vetcare.agenda.model.TipoCita;

public record HorarioVeterinarioResponse(
		String id,
		String veterinarioId,
		String veterinarioNombre,
		List<DayOfWeek> diasSemana,
		LocalTime horaInicio,
		LocalTime horaFin,
		int duracionCitaMin,
		int cuposDiarios,
		TipoCita tipo,
		List<LocalTime> franjasGeneradas) {

	public static HorarioVeterinarioResponse de(HorarioVeterinario h, List<LocalTime> franjas) {
		return new HorarioVeterinarioResponse(
				h.getId(),
				h.getVeterinarioId(),
				h.getVeterinarioNombre(),
				h.getDiasSemana(),
				h.getHoraInicio(),
				h.getHoraFin(),
				h.getDuracionCitaMin(),
				h.getCuposDiarios(),
				h.getTipo(),
				franjas);
	}
}

