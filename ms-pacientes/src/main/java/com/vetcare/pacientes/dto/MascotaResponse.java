package com.vetcare.pacientes.dto;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

import com.vetcare.pacientes.model.CambioPropietario;
import com.vetcare.pacientes.model.EstadoMascota;
import com.vetcare.pacientes.model.Mascota;
import com.vetcare.pacientes.model.Propietario;

/**
 * Respuesta de mascota con la edad calculada a la fecha actual (HU-012, HU-015).
 */
public record MascotaResponse(
		String id,
		String codigo,
		String nombre,
		String especie,
		String raza,
		String sexo,
		LocalDate fechaNacimiento,
		String edadCalculada,
		Double pesoKg,
		String propietarioId,
		String propietarioNombre,
		String propietarioTelefono,
		String propietarioCorreo,
		List<String> alergias,
		List<String> condicionesCronicas,
		EstadoMascota estado,
		String motivoInactivacion,
		List<CambioPropietario> historialPropietarios) {

	public static MascotaResponse de(Mascota m, Propietario p) {
		return new MascotaResponse(
				m.getId(),
				m.getCodigo(),
				m.getNombre(),
				m.getEspecie(),
				m.getRaza(),
				m.getSexo(),
				m.getFechaNacimiento(),
				calcularEdad(m.getFechaNacimiento()),
				m.getPesoKg(),
				m.getPropietarioId(),
				p != null ? p.getNombre() : null,
				p != null ? p.getTelefono() : null,
				p != null ? p.getCorreo() : null,
				m.getAlergias() != null ? m.getAlergias() : List.of(),
				m.getCondicionesCronicas() != null ? m.getCondicionesCronicas() : List.of(),
				m.getEstado(),
				m.getMotivoInactivacion(),
				m.getHistorialPropietarios() != null ? m.getHistorialPropietarios() : List.of());
	}

	public static String calcularEdad(LocalDate fechaNacimiento) {
		if (fechaNacimiento == null) {
			return "N/D";
		}
		Period periodo = Period.between(fechaNacimiento, LocalDate.now());
		int anos = Math.max(0, periodo.getYears());
		int meses = Math.max(0, periodo.getMonths());
		if (anos > 0 && meses > 0) {
			return anos + (anos == 1 ? " año, " : " años, ") + meses + (meses == 1 ? " mes" : " meses");
		}
		if (anos > 0) {
			return anos + (anos == 1 ? " año" : " años");
		}
		return meses + (meses == 1 ? " mes" : " meses");
	}
}

