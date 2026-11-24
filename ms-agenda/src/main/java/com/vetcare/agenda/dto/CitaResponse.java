package com.vetcare.agenda.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import com.vetcare.agenda.model.Cita;
import com.vetcare.agenda.model.EstadoCita;
import com.vetcare.agenda.model.TipoCita;

public record CitaResponse(
		String id,
		String mascotaId,
		String mascotaNombre,
		String mascotaCodigo,
		String propietarioId,
		String propietarioNombre,
		String propietarioCorreo,
		String veterinarioId,
		String veterinarioNombre,
		LocalDate fecha,
		LocalTime hora,
		String motivo,
		TipoCita tipo,
		EstadoCita estado,
		LocalTime horaLlegada,
		String motivoCancelacion,
		String observaciones,
		boolean facturado) {

	public static CitaResponse de(Cita c) {
		return new CitaResponse(
				c.getId(),
				c.getMascotaId(),
				c.getMascotaNombre(),
				c.getMascotaCodigo(),
				c.getPropietarioId(),
				c.getPropietarioNombre(),
				c.getPropietarioCorreo(),
				c.getVeterinarioId(),
				c.getVeterinarioNombre(),
				c.getFecha(),
				c.getHora(),
				c.getMotivo(),
				c.getTipo(),
				c.getEstado(),
				c.getHoraLlegada(),
				c.getMotivoCancelacion(),
				c.getObservaciones(),
				c.isFacturado());
	}
}

