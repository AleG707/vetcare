package com.vetcare.pacientes.dto;

import java.util.List;
import java.util.Map;

/**
 * Reporte de mascotas activas agrupado por especie y raza (HU-019).
 */
public record ReporteEspeciesResponse(
		long totalMascotasActivas,
		List<EspecieResumen> porEspecie) {

	public record EspecieResumen(
			String especie,
			long total,
			Map<String, Long> porRaza) {
	}
}

