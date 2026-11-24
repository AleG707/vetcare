package com.vetcare.web.client;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
public class FacturacionWebClient {

    private final RestClient restClient;

    public FacturacionWebClient(@Qualifier("facturacionRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public List<Map<String, Object>> listarTarifas() {
        List<Map<String, Object>> res = restClient.get().uri("/api/tarifas")
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public Map<String, Object> actualizarTarifa(String id, Map<String, Object> payload) {
        return restClient.put().uri("/api/tarifas/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<Map<String, Object>> obtenerItemsPendientesMascota(String mascotaId) {
        List<Map<String, Object>> res = restClient.get().uri("/api/facturas/pendientes-mascota/{id}", mascotaId)
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public List<Map<String, Object>> listarFacturas(String mascotaId, String estado) {
        StringBuilder sb = new StringBuilder("/api/facturas?");
        if (estado != null && !estado.isBlank()) sb.append("estado=").append(estado).append("&");
        if (mascotaId != null && !mascotaId.isBlank()) sb.append("mascotaId=").append(mascotaId);
        List<Map<String, Object>> res = restClient.get().uri(sb.toString())
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public Map<String, Object> obtenerFactura(String id) {
        return restClient.get().uri("/api/facturas/{id}", id)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> emitirFactura(Map<String, Object> payload) {
        return restClient.post().uri("/api/facturas")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> aplicarDescuento(String facturaId, BigDecimal descuentoPct) {
        return restClient.patch().uri("/api/facturas/{id}/descuento", facturaId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("descuentoPct", descuentoPct))
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> registrarPago(String facturaId, String medio, BigDecimal valor) {
        return restClient.post().uri("/api/facturas/{id}/pagos", facturaId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("medio", medio, "valor", valor))
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> anularFactura(String facturaId, String motivo) {
        return restClient.patch().uri("/api/facturas/{id}/anular", facturaId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("motivo", motivo))
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> enviarFacturaPorCorreo(String facturaId) {
        return restClient.post().uri("/api/facturas/{id}/enviar", facturaId)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<Map<String, Object>> listarCajas() {
        List<Map<String, Object>> res = restClient.get().uri("/api/cajas")
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public Map<String, Object> abrirCaja(BigDecimal montoInicial) {
        return restClient.post().uri("/api/cajas/apertura")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("montoInicial", montoInicial))
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> cerrarCaja(BigDecimal montoContado) {
        return restClient.post().uri("/api/cajas/cierre")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("montoContado", montoContado))
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<Map<String, Object>> misFacturasPortal() {
        List<Map<String, Object>> res = restClient.get().uri("/api/portal/facturas")
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public Map<String, Object> reporteFacturacion(String desde, String hasta) {
        return restClient.get().uri("/api/reportes/resumen?desde={d}&hasta={h}", desde, hasta)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> obtenerTableroAdmin(String desde, String hasta) {
        return restClient.get().uri("/api/reportes/tablero?desde={d}&hasta={h}", desde, hasta)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }
}
