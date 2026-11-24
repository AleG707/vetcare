package com.vetcare.pacientes.client;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

import com.vetcare.common.client.ServiciosClientes;

/**
 * Cliente hacia ms-historia-clinica y ms-agenda desde ms-pacientes.
 * <ul>
 * <li>Al registrar una mascota (HU-012), solicita inicializar su historia clínica vacía; si ms-historia-clinica
 * no está levantado en ese instante, la historia se inicializa de forma perezosa al consultarla.</li>
 * <li>En el panel del propietario (HU-071), consulta próximas citas y vacunas pendientes.</li>
 * </ul>
 */
@Component
public class ServiciosRemotosPacientesClient {

	private static final Logger log = LoggerFactory.getLogger(ServiciosRemotosPacientesClient.class);

	private final ServiciosClientes clientes;

	public ServiciosRemotosPacientesClient(ServiciosClientes clientes) {
		this.clientes = clientes;
	}

	public void inicializarHistoriaClinica(String mascotaId) {
		try {
			clientes.historia().get()
					.uri("/api/historias/{mascotaId}", mascotaId)
					.retrieve()
					.toBodilessEntity();
		} catch (RuntimeException e) {
			log.debug("Historia clínica de {} se inicializará en el primer acceso ({})", mascotaId, e.getMessage());
		}
	}

	public List<Map<String, Object>> consultarCitasPortal() {
		try {
			List<Map<String, Object>> resp = clientes.agenda().get()
					.uri("/api/portal/citas")
					.retrieve()
					.body(new ParameterizedTypeReference<List<Map<String, Object>>>() {
					});
			return resp != null ? resp : List.of();
		} catch (RuntimeException e) {
			log.debug("No se pudieron consultar citas del portal: {}", e.getMessage());
			return List.of();
		}
	}

	public List<Map<String, Object>> consultarVacunasMascotaPortal(String mascotaId) {
		try {
			List<Map<String, Object>> resp = clientes.historia().get()
					.uri("/api/portal/mascotas/{id}/vacunas", mascotaId)
					.retrieve()
					.body(new ParameterizedTypeReference<List<Map<String, Object>>>() {
					});
			return resp != null ? resp : List.of();
		} catch (RuntimeException e) {
			log.debug("No se pudieron consultar vacunas de {} en el portal: {}", mascotaId, e.getMessage());
			return List.of();
		}
	}
}

