package com.vetcare.pacientes.dto;

import java.util.List;

/**
 * Actualización de alergias y condiciones crónicas (HU-016).
 */
public record AlertasMascotaRequest(
		List<String> alergias,
		List<String> condicionesCronicas) {
}

