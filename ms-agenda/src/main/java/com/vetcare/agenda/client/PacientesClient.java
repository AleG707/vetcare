package com.vetcare.agenda.client;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

import com.vetcare.common.client.ServiciosClientes;
import com.vetcare.common.exception.ConflictoException;
import com.vetcare.common.exception.RecursoNoEncontradoException;

/**
 * Cliente hacia ms-pacientes para validar que la mascota exista y esté ACTIVA (HU-017, HU-022) y obtener los
 * nombres de mascota, propietario y veterinario.
 */
@Component
public class PacientesClient {

	private static final Logger log = LoggerFactory.getLogger(PacientesClient.class);

	private final ServiciosClientes clientes;

	public PacientesClient(ServiciosClientes clientes) {
		this.clientes = clientes;
	}

	public record DatosMascota(
			String id,
			String codigo,
			String nombre,
			String estado,
			String propietarioId,
			String propietarioNombre,
			String propietarioCorreo) {
	}

	public DatosMascota validarYObtenerMascotaActiva(String mascotaId) {
		Map<String, Object> m = clientes.pacientes().get()
				.uri("/api/mascotas/{id}", mascotaId)
				.retrieve()
				.body(new ParameterizedTypeReference<Map<String, Object>>() {
				});
		if (m == null) {
			throw new RecursoNoEncontradoException("Mascota no encontrada");
		}
		String estado = valor(m, "estado");
		if (estado != null && !"ACTIVA".equalsIgnoreCase(estado)) {
			throw new ConflictoException("Mascota inactiva");
		}
		return new DatosMascota(
				valor(m, "id"),
				valor(m, "codigo"),
				valor(m, "nombre"),
				estado,
				valor(m, "propietarioId"),
				valor(m, "propietarioNombre"),
				valor(m, "propietarioCorreo"));
	}

	public String obtenerNombreVeterinario(String veterinarioId) {
		if ("PELUQUERIA".equalsIgnoreCase(veterinarioId)) {
			return "Área de Peluquería y Estética";
		}
		try {
			Map<String, Object> u = clientes.pacientes().get()
					.uri("/api/usuarios/{id}", veterinarioId)
					.retrieve()
					.body(new ParameterizedTypeReference<Map<String, Object>>() {
					});
			return u != null && u.get("nombre") != null ? u.get("nombre").toString() : veterinarioId;
		} catch (RuntimeException e) {
			log.debug("No se pudo consultar el nombre del veterinario {}: {}", veterinarioId, e.getMessage());
			return veterinarioId;
		}
	}

	private static String valor(Map<String, Object> mapa, String clave) {
		Object v = mapa.get(clave);
		return v != null ? v.toString() : null;
	}
}

