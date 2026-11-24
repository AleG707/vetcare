package com.vetcare.agenda.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import com.vetcare.agenda.model.EstadoCita;

/**
 * Reprogramar o cancelar una cita (HU-025).
 * Si se cancela ({@code estado == CANCELADA} o {@code cancelar == true}), {@code motivoCancelacion} es obligatorio.
 */
public record ReprogramarOCancelarCitaRequest(
		LocalDate nuevaFecha,
		LocalTime nuevaHora,
		String nuevoVeterinarioId,
		Boolean cancelar,
		EstadoCita estado,
		String motivoCancelacion) {
}

