package com.vetcare.agenda.dto;

import com.vetcare.agenda.model.EstadoCita;

import jakarta.validation.constraints.NotNull;

public record CambiarEstadoCitaRequest(
		@NotNull(message = "es obligatorio")
		EstadoCita estado,

		String observaciones) {
}

