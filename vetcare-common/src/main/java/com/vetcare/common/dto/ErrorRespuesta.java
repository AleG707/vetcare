package com.vetcare.common.dto;

import java.time.LocalDateTime;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Formato estándar de error de todas las APIs de VetCare (HU-079).
 * <pre>
 * { "timestamp": "...", "status": 422, "error": "Unprocessable Entity",
 *   "mensaje": "No se puede despachar sin fórmula vigente", "ruta": "/api/despachos" }
 * </pre>
 * {@code campos} solo se incluye en los errores de validación (detalle por campo).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorRespuesta(
		LocalDateTime timestamp,
		int status,
		String error,
		String mensaje,
		String ruta,
		Map<String, String> campos) {

	public ErrorRespuesta(int status, String error, String mensaje, String ruta) {
		this(LocalDateTime.now(), status, error, mensaje, ruta, null);
	}

	public ErrorRespuesta(int status, String error, String mensaje, String ruta, Map<String, String> campos) {
		this(LocalDateTime.now(), status, error, mensaje, ruta, campos);
	}
}

