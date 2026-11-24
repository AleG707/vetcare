package com.vetcare.pacientes.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Transferencia de una mascota a otro propietario (HU-018).
 */
public record TransferirMascotaRequest(
		@NotBlank(message = "es obligatorio")
		String nuevoPropietarioId,

		String observacion) {
}

