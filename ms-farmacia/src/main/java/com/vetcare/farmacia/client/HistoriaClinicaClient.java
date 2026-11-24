package com.vetcare.farmacia.client;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vetcare.common.client.ServiciosClientes;

/**
 * Cliente de ms-farmacia hacia ms-historia-clinica para consultar la vigencia de una fórmula (RN-02) y
 * reportar las cantidades despachadas.
 */
@Component
public class HistoriaClinicaClient {

	private final ServiciosClientes clientes;

	public HistoriaClinicaClient(ServiciosClientes clientes) {
		this.clientes = clientes;
	}

	public record ItemFormulaRemota(
			String medicamentoId,
			String nombre,
			int cantidad,
			int cantidadDespachada) {

		public int cantidadPendiente() {
			return Math.max(0, cantidad - cantidadDespachada);
		}
	}

	public record VigenciaFormulaRemota(
			String formulaId,
			String mascotaId,
			String mascotaNombre,
			boolean vigente,
			String estado,
			String motivoNoVigente,
			List<ItemFormulaRemota> items) {
	}

	public VigenciaFormulaRemota consultarVigenciaFormula(String formulaId) {
		return clientes.historia().get()
				.uri("/api/formulas/{id}/vigencia", formulaId)
				.retrieve()
				.body(VigenciaFormulaRemota.class);
	}

	public void registrarDespachoEnFormula(String formulaId, List<Map<String, Object>> itemsDespachados) {
		clientes.historia().patch()
				.uri("/api/formulas/{id}/despacho", formulaId)
				.body(Map.of("items", itemsDespachados))
				.retrieve()
				.toBodilessEntity();
	}
}

