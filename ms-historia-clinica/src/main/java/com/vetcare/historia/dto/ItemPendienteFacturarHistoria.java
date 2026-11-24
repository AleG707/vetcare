package com.vetcare.historia.dto;

import java.time.LocalDateTime;

/**
 * Ítem clínico pendiente de facturar: consulta cerrada, examen completado o estancia hospitalaria con alta.
 */
public record ItemPendienteFacturarHistoria(
		String id,
		String mascotaId,
		String tipo,
		String descripcion,
		int cantidad,
		LocalDateTime fecha,
		boolean facturado) {
}

