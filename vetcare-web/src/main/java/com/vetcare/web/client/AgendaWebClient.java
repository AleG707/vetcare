package com.vetcare.web.client;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class AgendaWebClient {

    private final RestClient restClient;

    public AgendaWebClient(@Qualifier("agendaRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public List<Map<String, Object>> listarHorarios() {
        List<Map<String, Object>> res = restClient.get().uri("/api/agenda/horarios")
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public Map<String, Object> configurarHorario(String veterinarioId, Map<String, Object> payload) {
        return restClient.post().uri("/api/agenda/veterinarios/{id}/horario", veterinarioId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<Map<String, Object>> consultarDisponibilidad(String veterinarioId, String fecha) {
        StringBuilder sb = new StringBuilder("/api/agenda/disponibilidad?");
        if (veterinarioId != null && !veterinarioId.isBlank()) sb.append("veterinarioId=").append(veterinarioId).append("&");
        if (fecha != null && !fecha.isBlank()) sb.append("fecha=").append(fecha);
        List<Map<String, Object>> res = restClient.get().uri(sb.toString())
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public List<Map<String, Object>> listarCitas(String fecha, String veterinarioId, String estado, String tipo) {
        StringBuilder sb = new StringBuilder("/api/citas?");
        if (fecha != null && !fecha.isBlank()) sb.append("fecha=").append(fecha).append("&");
        if (veterinarioId != null && !veterinarioId.isBlank()) sb.append("veterinarioId=").append(veterinarioId).append("&");
        if (tipo != null && !tipo.isBlank()) sb.append("tipo=").append(tipo);
        List<Map<String, Object>> res = restClient.get().uri(sb.toString())
                .retrieve().body(new ParameterizedTypeReference<>() {});
        if (res == null) return Collections.emptyList();
        if (estado != null && !estado.isBlank()) {
            return res.stream()
                    .filter(c -> estado.equalsIgnoreCase(String.valueOf(c.get("estado"))))
                    .toList();
        }
        return res;
    }

    public Map<String, Object> obtenerCita(String id) {
        return restClient.get().uri("/api/citas/{id}", id)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> agendarCita(Map<String, Object> payload) {
        return restClient.post().uri("/api/citas")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> reprogramarCita(String id, Map<String, Object> payload) {
        return restClient.patch().uri("/api/citas/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> cancelarCita(String id, String motivo) {
        Map<String, Object> body = new HashMap<>();
        body.put("cancelar", true);
        body.put("estado", "CANCELADA");
        body.put("motivoCancelacion", motivo);
        return restClient.patch().uri("/api/citas/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> registrarLlegada(String id) {
        return restClient.patch().uri("/api/citas/{id}/llegada", id)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> cambiarEstadoCita(String id, String estado, String observaciones) {
        return restClient.patch().uri("/api/citas/{id}/estado", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("estado", estado, "observaciones", observaciones != null ? observaciones : ""))
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> finalizarPeluqueria(String id, String observaciones) {
        return restClient.patch().uri("/api/citas/peluqueria/{id}/finalizar", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("observaciones", observaciones))
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<Map<String, Object>> misCitasPortal() {
        List<Map<String, Object>> res = restClient.get().uri("/api/portal/citas")
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public Map<String, Object> solicitarCitaPortal(Map<String, Object> payload) {
        return restClient.post().uri("/api/portal/citas")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> reporteCitas(String desde, String hasta) {
        return restClient.get().uri("/api/reportes/resumen?desde={d}&hasta={h}", desde, hasta)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }
}
