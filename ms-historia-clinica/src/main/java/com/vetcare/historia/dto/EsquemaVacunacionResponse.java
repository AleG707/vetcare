package com.vetcare.historia.dto;

import com.vetcare.historia.model.EsquemaVacunacion;

public record EsquemaVacunacionResponse(
		String id,
		String especie,
		String vacuna,
		int numeroDosis,
		int intervaloDias) {

	public static EsquemaVacunacionResponse de(EsquemaVacunacion e) {
		return new EsquemaVacunacionResponse(
				e.getId(),
				e.getEspecie(),
				e.getVacuna(),
				e.getNumeroDosis(),
				e.getIntervaloDias());
	}
}

