package com.vetcare.facturacion.client;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

import com.vetcare.common.client.ServiciosClientes;
import com.vetcare.common.exception.RecursoNoEncontradoException;

/**
 * Cliente hacia ms-pacientes, ms-historia-clinica, ms-farmacia y ms-agenda para consolidar ítems pendientes de
 * facturar (HU-061), marcar/desmarcar como facturados (HU-065) y armar el tablero del administrador (HU-072).
 */
@Component
public class ServiciosRemotosFacturacionClient {

	private static final Logger log = LoggerFactory.getLogger(ServiciosRemotosFacturacionClient.class);

	private final ServiciosClientes clientes;

	public ServiciosRemotosFacturacionClient(ServiciosClientes clientes) {
		this.clientes = clientes;
	}

	public record DatosMascotaFactura(
			String id,
			String codigo,
			String nombre,
			String propietarioId,
			String propietarioNombre,
			String propietarioCorreo) {
	}

	public record ItemHistoriaPendiente(
			String id,
			String mascotaId,
			String tipo,
			String descripcion,
			int cantidad) {
	}

	public record ItemDespachoPendiente(
			String id,
			String formulaId,
			String mascotaId,
			BigDecimal total,
			List<Map<String, Object>> items) {
	}

	public record ItemAgendaPendiente(
			String id,
			String mascotaId,
			String motivo,
			String observaciones) {
	}

	public DatosMascotaFactura obtenerMascota(String mascotaId) {
		Map<String, Object> m = clientes.pacientes().get()
				.uri("/api/mascotas/{id}", mascotaId)
				.retrieve()
				.body(new ParameterizedTypeReference<Map<String, Object>>() {
				});
		if (m == null) {
			throw new RecursoNoEncontradoException("Mascota no encontrada: " + mascotaId);
		}
		return new DatosMascotaFactura(
				valor(m, "id"),
				valor(m, "codigo"),
				valor(m, "nombre"),
				valor(m, "propietarioId"),
				valor(m, "propietarioNombre"),
				valor(m, "propietarioCorreo"));
	}

	public List<ItemHistoriaPendiente> obtenerPendientesHistoria(String mascotaId) {
		try {
			List<ItemHistoriaPendiente> items = clientes.historia().get()
					.uri("/api/historias/{mascotaId}/pendientes-facturar", mascotaId)
					.retrieve()
					.body(new ParameterizedTypeReference<List<ItemHistoriaPendiente>>() {
					});
			return items != null ? items : List.of();
		} catch (RuntimeException e) {
			log.warn("No se pudieron consultar pendientes en ms-historia-clinica para {}: {}", mascotaId,
					e.getMessage());
			return List.of();
		}
	}

	public List<ItemDespachoPendiente> obtenerPendientesFarmacia(String mascotaId) {
		try {
			List<ItemDespachoPendiente> items = clientes.farmacia().get()
					.uri(uriBuilder -> uriBuilder.path("/api/despachos/pendientes-facturar")
							.queryParam("mascotaId", mascotaId).build())
					.retrieve()
					.body(new ParameterizedTypeReference<List<ItemDespachoPendiente>>() {
					});
			return items != null ? items : List.of();
		} catch (RuntimeException e) {
			log.warn("No se pudieron consultar pendientes en ms-farmacia para {}: {}", mascotaId, e.getMessage());
			return List.of();
		}
	}

	public List<ItemAgendaPendiente> obtenerPendientesAgenda(String mascotaId) {
		try {
			List<ItemAgendaPendiente> items = clientes.agenda().get()
					.uri(uriBuilder -> uriBuilder.path("/api/citas/pendientes-facturar")
							.queryParam("mascotaId", mascotaId).build())
					.retrieve()
					.body(new ParameterizedTypeReference<List<ItemAgendaPendiente>>() {
					});
			return items != null ? items : List.of();
		} catch (RuntimeException e) {
			log.warn("No se pudieron consultar pendientes en ms-agenda para {}: {}", mascotaId, e.getMessage());
			return List.of();
		}
	}

	public void marcarFacturadoHistoria(String itemId, boolean facturado) {
		try {
			clientes.historia().patch()
					.uri("/api/historias/items/{id}/facturado", itemId)
					.body(Map.of("facturado", facturado))
					.retrieve()
					.toBodilessEntity();
		} catch (RuntimeException e) {
			log.warn("No se pudo marcar facturado={} en ms-historia-clinica para {}: {}", facturado, itemId,
					e.getMessage());
		}
	}

	public void marcarFacturadoFarmacia(String despachoId, boolean facturado) {
		try {
			clientes.farmacia().patch()
					.uri("/api/despachos/{id}/facturado", despachoId)
					.body(Map.of("facturado", facturado))
					.retrieve()
					.toBodilessEntity();
		} catch (RuntimeException e) {
			log.warn("No se pudo marcar facturado={} en ms-farmacia para {}: {}", facturado, despachoId,
					e.getMessage());
		}
	}

	public void marcarFacturadoAgenda(String citaId, boolean facturado) {
		try {
			clientes.agenda().patch()
					.uri("/api/citas/{id}/facturado", citaId)
					.body(Map.of("facturado", facturado))
					.retrieve()
					.toBodilessEntity();
		} catch (RuntimeException e) {
			log.warn("No se pudo marcar facturado={} en ms-agenda para {}: {}", facturado, citaId, e.getMessage());
		}
	}

	public Map<String, Object> consultarResumenRemoto(String servicio, LocalDate desde, LocalDate hasta) {
		try {
			var client = switch (servicio) {
			case "agenda" -> clientes.agenda();
			case "historia" -> clientes.historia();
			case "farmacia" -> clientes.farmacia();
			default -> throw new IllegalArgumentException(servicio);
			};
			Map<String, Object> resp = client.get()
					.uri(u -> u.path("/api/reportes/resumen")
							.queryParam("desde", desde)
							.queryParam("hasta", hasta)
							.build())
					.retrieve()
					.body(new ParameterizedTypeReference<Map<String, Object>>() {
					});
			return resp != null ? resp : Map.of();
		} catch (RuntimeException e) {
			log.debug("No se pudo obtener resumen de {}: {}", servicio, e.getMessage());
			return Map.of();
		}
	}

	private static String valor(Map<String, Object> mapa, String clave) {
		Object v = mapa.get(clave);
		return v != null ? v.toString() : null;
	}
}

