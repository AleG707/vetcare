package com.vetcare.historia.client;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

import com.vetcare.common.client.ServiciosClientes;
import com.vetcare.common.exception.RecursoNoEncontradoException;

/**
 * Cliente de ms-historia-clinica hacia ms-pacientes y ms-agenda.
 */
@Component
public class ServiciosRemotosHistoriaClient {

	private static final Logger log = LoggerFactory.getLogger(ServiciosRemotosHistoriaClient.class);

	private final ServiciosClientes clientes;

	public ServiciosRemotosHistoriaClient(ServiciosClientes clientes) {
		this.clientes = clientes;
	}

	public record InfoMascota(
			String id,
			String codigo,
			String nombre,
			String especie,
			String raza,
			String propietarioId,
			String propietarioNombre,
			String propietarioTelefono,
			List<String> alergias,
			List<String> condicionesCronicas) {
	}

	public record InfoCita(
			String id,
			String mascotaId,
			String mascotaNombre,
			String veterinarioId,
			String veterinarioNombre,
			String estado,
			String motivo) {
	}

	@SuppressWarnings("unchecked")
	public InfoMascota obtenerMascota(String mascotaId) {
		Map<String, Object> m = clientes.pacientes().get()
				.uri("/api/mascotas/{id}", mascotaId)
				.retrieve()
				.body(new ParameterizedTypeReference<Map<String, Object>>() {
				});
		if (m == null) {
			throw new RecursoNoEncontradoException("Mascota no encontrada");
		}
		List<String> alergias = m.get("alergias") instanceof List<?> l
				? ((List<Object>) l).stream().map(Object::toString).toList()
				: List.of();
		List<String> cronicas = m.get("condicionesCronicas") instanceof List<?> l
				? ((List<Object>) l).stream().map(Object::toString).toList()
				: List.of();
		return new InfoMascota(
				valor(m, "id"),
				valor(m, "codigo"),
				valor(m, "nombre"),
				valor(m, "especie"),
				valor(m, "raza"),
				valor(m, "propietarioId"),
				valor(m, "propietarioNombre"),
				valor(m, "propietarioTelefono"),
				alergias,
				cronicas);
	}

	public InfoCita obtenerCita(String citaId) {
		Map<String, Object> c = clientes.agenda().get()
				.uri("/api/citas/{id}", citaId)
				.retrieve()
				.body(new ParameterizedTypeReference<Map<String, Object>>() {
				});
		if (c == null) {
			throw new RecursoNoEncontradoException("Cita no encontrada");
		}
		return new InfoCita(
				valor(c, "id"),
				valor(c, "mascotaId"),
				valor(c, "mascotaNombre"),
				valor(c, "veterinarioId"),
				valor(c, "veterinarioNombre"),
				valor(c, "estado"),
				valor(c, "motivo"));
	}

	public void cambiarEstadoCita(String citaId, String nuevoEstado) {
		try {
			clientes.agenda().patch()
					.uri("/api/citas/{id}/estado", citaId)
					.body(Map.of("estado", nuevoEstado))
					.retrieve()
					.toBodilessEntity();
		} catch (RuntimeException e) {
			log.warn("No se pudo actualizar el estado de la cita {} a {}: {}", citaId, nuevoEstado, e.getMessage());
		}
	}

	private static String valor(Map<String, Object> mapa, String clave) {
		Object v = mapa.get(clave);
		return v != null ? v.toString() : null;
	}
}

