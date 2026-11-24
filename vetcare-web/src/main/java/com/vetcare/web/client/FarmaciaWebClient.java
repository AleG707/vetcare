package com.vetcare.web.client;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
public class FarmaciaWebClient {

    private final RestClient restClient;

    public FarmaciaWebClient(@Qualifier("farmaciaRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public List<Map<String, Object>> listarMedicamentos(String q) {
        List<Map<String, Object>> res = restClient.get().uri("/api/medicamentos")
                .retrieve().body(new ParameterizedTypeReference<>() {});
        if (res == null) return Collections.emptyList();
        if (q != null && !q.isBlank()) {
            String filtro = q.toLowerCase();
            return res.stream()
                    .filter(m -> String.valueOf(m.get("nombre")).toLowerCase().contains(filtro)
                            || String.valueOf(m.get("codigo")).toLowerCase().contains(filtro)
                            || String.valueOf(m.get("presentacion")).toLowerCase().contains(filtro))
                    .toList();
        }
        return res;
    }

    public Map<String, Object> obtenerMedicamento(String id) {
        return restClient.get().uri("/api/medicamentos/{id}", id)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> crearMedicamento(Map<String, Object> payload) {
        return restClient.post().uri("/api/medicamentos")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> ingresarLote(String medicamentoId, Map<String, Object> payload) {
        return restClient.post().uri("/api/medicamentos/{id}/lotes", medicamentoId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<Map<String, Object>> obtenerKardex(String medicamentoId) {
        List<Map<String, Object>> res = restClient.get().uri("/api/medicamentos/{id}/kardex", medicamentoId)
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public List<Map<String, Object>> listarAlertasStock() {
        List<Map<String, Object>> res = restClient.get().uri("/api/medicamentos/alertas-stock")
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public List<Map<String, Object>> listarLotesPorVencer(int dias) {
        List<Map<String, Object>> res = restClient.get().uri("/api/lotes/por-vencer?dias={d}", dias)
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public List<Map<String, Object>> listarDespachos() {
        List<Map<String, Object>> res = restClient.get().uri("/api/despachos")
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public Map<String, Object> despacharFormula(Map<String, Object> payload) {
        return restClient.post().uri("/api/despachos")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<Map<String, Object>> listarProveedores() {
        List<Map<String, Object>> res = restClient.get().uri("/api/proveedores")
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public Map<String, Object> crearProveedor(Map<String, Object> payload) {
        return restClient.post().uri("/api/proveedores")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<Map<String, Object>> listarOrdenesCompra() {
        List<Map<String, Object>> res = restClient.get().uri("/api/ordenes-compra")
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public List<Map<String, Object>> listarMisOrdenesProveedor() {
        List<Map<String, Object>> res = restClient.get().uri("/api/proveedores/me/ordenes")
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public Map<String, Object> crearOrdenCompra(Map<String, Object> payload) {
        return restClient.post().uri("/api/ordenes-compra")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> confirmarOrdenProveedor(String ordenId, String fechaEntregaEstimada) {
        return restClient.patch().uri("/api/proveedores/me/ordenes/{id}/confirmar", ordenId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("fechaEntregaEstimada", fechaEntregaEstimada))
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> recibirOrdenCompra(String ordenId, Map<String, Object> payload) {
        return restClient.post().uri("/api/ordenes-compra/{id}/recepcion", ordenId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> reporteFarmacia(String desde, String hasta) {
        return restClient.get().uri("/api/reportes/resumen?desde={d}&hasta={h}", desde, hasta)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }
}
