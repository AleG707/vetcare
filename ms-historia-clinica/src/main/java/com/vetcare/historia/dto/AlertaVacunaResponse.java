package com.vetcare.historia.dto;

import java.time.LocalDate;

/**
 * Alerta de vacuna próxima a vencer o vencida con datos de contacto del propietario (HU-038, RN-01).
 */
public record AlertaVacunaResponse(
		String mascotaId,
		String mascotaNombre,
		String mascotaCodigo,
		String propietarioId,
		String propietarioNombre,
		String propietarioTelefono,
		String vacuna,
		int dosisAnterior,
		LocalDate fechaAplicacion,
		LocalDate proximaDosis,
		long diasRestantes,
		String estadoAlerta) {
}

