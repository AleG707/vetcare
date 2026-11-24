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
public class PacientesWebClient {

    private final RestClient restClient;

    public PacientesWebClient(@Qualifier("pacientesRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public List<Map<String, Object>> listarUsuarios(String rol) {
        String uri = (rol != null && !rol.isBlank()) ? "/api/usuarios?tamano=100&rol=" + rol : "/api/usuarios?tamano=100";
        List<Map<String, Object>> res = restClient.get().uri(uri)
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public Map<String, Object> crearUsuario(Map<String, Object> payload) {
        return restClient.post().uri("/api/usuarios")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> cambiarEstadoUsuario(String id, boolean activo) {
        return restClient.patch().uri("/api/usuarios/{id}/estado", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("activo", activo))
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> cambiarPassword(String passwordActual, String passwordNueva) {
        return restClient.put().uri("/api/usuarios/me/contrasena")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("contrasenaActual", passwordActual, "contrasenaNueva", passwordNueva))
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<Map<String, Object>> listarPropietarios(String q) {
        String uri = (q != null && !q.isBlank()) ? "/api/propietarios?tamano=100&q=" + q : "/api/propietarios?tamano=100";
        List<Map<String, Object>> res = restClient.get().uri(uri)
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public Map<String, Object> obtenerPropietario(String id) {
        return restClient.get().uri("/api/propietarios/{id}", id)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> crearPropietario(Map<String, Object> payload) {
        return restClient.post().uri("/api/propietarios")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> editarPropietario(String id, Map<String, Object> payload) {
        return restClient.put().uri("/api/propietarios/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<Map<String, Object>> listarMascotas(String q, String propietarioId) {
        List<Map<String, Object>> res;
        if (propietarioId != null && !propietarioId.isBlank()) {
            res = restClient.get().uri("/api/propietarios/{id}/mascotas?incluirInactivas=true", propietarioId)
                    .retrieve().body(new ParameterizedTypeReference<>() {});
        } else {
            res = restClient.get().uri("/api/mascotas")
                    .retrieve().body(new ParameterizedTypeReference<>() {});
        }
        if (res == null) return Collections.emptyList();
        if (q != null && !q.isBlank()) {
            String filtro = q.toLowerCase();
            return res.stream()
                    .filter(m -> String.valueOf(m.get("nombre")).toLowerCase().contains(filtro)
                            || String.valueOf(m.get("codigo")).toLowerCase().contains(filtro)
                            || String.valueOf(m.get("especie")).toLowerCase().contains(filtro)
                            || String.valueOf(m.get("raza")).toLowerCase().contains(filtro))
                    .toList();
        }
        return res;
    }

    public Map<String, Object> obtenerMascota(String id) {
        return restClient.get().uri("/api/mascotas/{id}", id)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> crearMascota(Map<String, Object> payload) {
        return restClient.post().uri("/api/mascotas")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> editarMascota(String id, Map<String, Object> payload) {
        return restClient.put().uri("/api/mascotas/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> actualizarAlertasMascota(String id, List<String> alergias, List<String> condicionesCronicas) {
        return restClient.patch().uri("/api/mascotas/{id}/alertas", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "alergias", alergias != null ? alergias : List.of(),
                        "condicionesCronicas", condicionesCronicas != null ? condicionesCronicas : List.of()
                ))
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> cambiarEstadoMascota(String id, String estado, String motivo) {
        return restClient.patch().uri("/api/mascotas/{id}/estado", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("estado", estado, "motivo", motivo != null ? motivo : ""))
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> transferirMascota(String id, String nuevoPropietarioId, String observacion) {
        return restClient.patch().uri("/api/mascotas/{id}/propietario", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("nuevoPropietarioId", nuevoPropietarioId, "observacion", observacion != null ? observacion : ""))
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<Map<String, Object>> misMascotasPortal() {
        List<Map<String, Object>> res = restClient.get().uri("/api/portal/mascotas")
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public Map<String, Object> miPanelPortal() {
        return restClient.get().uri("/api/portal/panel")
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }
}
