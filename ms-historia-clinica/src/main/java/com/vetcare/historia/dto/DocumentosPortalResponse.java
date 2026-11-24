package com.vetcare.historia.dto;

import java.util.List;

import com.vetcare.historia.model.FormulaMedica;
import com.vetcare.historia.model.OrdenLaboratorio;

/**
 * Documentos publicados de una mascota para el portal del propietario (HU-050).
 */
public record DocumentosPortalResponse(
		String mascotaId,
		String mascotaNombre,
		List<FormulaMedica> formulas,
		List<OrdenLaboratorio> resultadosLaboratorio) {
}

