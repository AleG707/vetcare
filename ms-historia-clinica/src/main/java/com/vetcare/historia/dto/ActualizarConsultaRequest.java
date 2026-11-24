package com.vetcare.historia.dto;

/**
 * Registro de anamnesis, examen físico, diagnóstico y plan (HU-033).
 */
public record ActualizarConsultaRequest(
		String anamnesis,
		String examenFisico,
		String diagnostico,
		String plan,
		String notaAclaratoria) {
}

