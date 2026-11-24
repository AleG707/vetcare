package com.vetcare.historia.dto;

import java.util.Comparator;
import java.util.List;

import com.vetcare.historia.model.AdjuntoClinico;
import com.vetcare.historia.model.ConsultaMedica;
import com.vetcare.historia.model.HistoriaClinica;
import com.vetcare.historia.model.Hospitalizacion;
import com.vetcare.historia.model.VacunaAplicada;

/**
 * DTO de respuesta de historia clínica completa ordenada cronológicamente de la más reciente a la más antigua (HU-034).
 */
public record HistoriaClinicaResponse(
		String id,
		String mascotaId,
		String mascotaNombre,
		String mascotaCodigo,
		String especie,
		String raza,
		String propietarioId,
		String propietarioNombre,
		String propietarioTelefono,
		List<String> alergias,
		List<String> condicionesCronicas,
		List<ConsultaMedica> consultas,
		List<VacunaAplicada> vacunas,
		List<Hospitalizacion> hospitalizaciones,
		List<AdjuntoClinico> adjuntos) {

	public static HistoriaClinicaResponse de(HistoriaClinica h) {
		List<ConsultaMedica> consultasOrd = h.getConsultas() == null ? List.of()
				: h.getConsultas().stream()
						.sorted(Comparator.comparing(ConsultaMedica::getFecha,
								Comparator.nullsLast(Comparator.reverseOrder())))
						.toList();
		List<VacunaAplicada> vacunasOrd = h.getVacunas() == null ? List.of()
				: h.getVacunas().stream()
						.sorted(Comparator.comparing(VacunaAplicada::getFechaAplicacion,
								Comparator.nullsLast(Comparator.reverseOrder())))
						.toList();
		List<Hospitalizacion> hospOrd = h.getHospitalizaciones() == null ? List.of()
				: h.getHospitalizaciones().stream()
						.sorted(Comparator.comparing(Hospitalizacion::getFechaIngreso,
								Comparator.nullsLast(Comparator.reverseOrder())))
						.toList();
		return new HistoriaClinicaResponse(
				h.getId(),
				h.getMascotaId(),
				h.getMascotaNombre(),
				h.getMascotaCodigo(),
				h.getEspecie(),
				h.getRaza(),
				h.getPropietarioId(),
				h.getPropietarioNombre(),
				h.getPropietarioTelefono(),
				h.getAlergias() != null ? h.getAlergias() : List.of(),
				h.getCondicionesCronicas() != null ? h.getCondicionesCronicas() : List.of(),
				consultasOrd,
				vacunasOrd,
				hospOrd,
				h.getAdjuntos() != null ? h.getAdjuntos() : List.of());
	}
}

