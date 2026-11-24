package com.vetcare.pacientes.dto;

import java.util.List;
import java.util.Map;

/**
 * Panel consolidado del propietario (HU-071).
 */
public record PanelPropietarioResponse(
		PropietarioResponse propietario,
		List<MascotaResponse> mascotas,
		List<Map<String, Object>> proximasCitas,
		List<Map<String, Object>> vacunasPendientes) {
}

