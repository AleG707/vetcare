package com.vetcare.web.client;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
public class HistoriaWebClient {

    private final RestClient restClient;

    public HistoriaWebClient(@Qualifier("historiaRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public Map<String, Object> obtenerHistoriaPorMascota(String mascotaId) {
        return restClient.get().uri("/api/historias/{id}", mascotaId)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> subirAdjunto(String mascotaId, String consultaId, String descripcion, MultipartFile archivo) throws IOException {
        MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
        if (consultaId != null && !consultaId.isBlank()) {
            parts.add("consultaId", consultaId);
        }
        if (descripcion != null && !descripcion.isBlank()) {
            parts.add("descripcion", descripcion);
        }
        byte[] bytes = archivo.getBytes();
        String filename = archivo.getOriginalFilename() != null ? archivo.getOriginalFilename() : "adjunto.pdf";
        parts.add("archivo", new ByteArrayResource(bytes) {
            @Override
            public String getFilename() {
                return filename;
            }
        });

        return restClient.post().uri("/api/historias/{id}/adjuntos", mascotaId)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(parts)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> abrirConsulta(String citaId) {
        return restClient.post().uri("/api/consultas")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("citaId", citaId))
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<Map<String, Object>> listarConsultas(String estado, String veterinarioId) {
        StringBuilder sb = new StringBuilder("/api/consultas?");
        if (estado != null && !estado.isBlank()) sb.append("estado=").append(estado).append("&");
        if (veterinarioId != null && !veterinarioId.isBlank()) sb.append("veterinarioId=").append(veterinarioId);
        List<Map<String, Object>> res = restClient.get().uri(sb.toString())
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public Map<String, Object> registrarSignosVitales(String consultaId, Map<String, Object> payload) {
        return restClient.post().uri("/api/consultas/{id}/signos-vitales", consultaId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> actualizarConsulta(String consultaId, Map<String, Object> payload) {
        return restClient.put().uri("/api/consultas/{id}", consultaId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> cerrarConsulta(String consultaId) {
        return restClient.patch().uri("/api/consultas/{id}/cerrar", consultaId)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> crearOrdenLaboratorio(String consultaId, Map<String, Object> payload) {
        return restClient.post().uri("/api/consultas/{id}/ordenes-laboratorio", consultaId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<Map<String, Object>> listarOrdenesLaboratorio(String estado) {
        String uri = (estado != null && !estado.isBlank())
                ? "/api/ordenes-laboratorio?estado=" + estado
                : "/api/ordenes-laboratorio";
        List<Map<String, Object>> res = restClient.get().uri(uri)
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public Map<String, Object> registrarResultadoLaboratorio(String ordenId, Map<String, Object> payload) {
        return restClient.put().uri("/api/ordenes-laboratorio/{id}/resultado", ordenId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> emitirFormula(String consultaId, Map<String, Object> payload) {
        return restClient.post().uri("/api/consultas/{id}/formulas", consultaId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<Map<String, Object>> listarFormulas() {
        List<Map<String, Object>> res = restClient.get().uri("/api/formulas")
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public Map<String, Object> consultarVigenciaFormula(String formulaId) {
        return restClient.get().uri("/api/formulas/{id}/vigencia", formulaId)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<Map<String, Object>> listarEsquemasVacunacion(String especie) {
        String uri = (especie != null && !especie.isBlank())
                ? "/api/esquemas-vacunacion?especie=" + especie
                : "/api/esquemas-vacunacion";
        List<Map<String, Object>> res = restClient.get().uri(uri)
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public Map<String, Object> guardarEsquemaVacunacion(Map<String, Object> payload) {
        return restClient.post().uri("/api/esquemas-vacunacion")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> aplicarVacuna(String mascotaId, Map<String, Object> payload) {
        return restClient.post().uri("/api/historias/{id}/vacunas", mascotaId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<Map<String, Object>> listarAlertasVacunas(int dias) {
        List<Map<String, Object>> res = restClient.get().uri("/api/vacunas/alertas?dias={d}", dias)
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public Map<String, Object> hospitalizar(Map<String, Object> payload) {
        return restClient.post().uri("/api/hospitalizaciones")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<Map<String, Object>> listarHospitalizacionesActivas() {
        List<Map<String, Object>> res = restClient.get().uri("/api/hospitalizaciones?estado=ACTIVA")
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public Map<String, Object> registrarEvolucionHospitalizacion(String hospId, Map<String, Object> payload) {
        return restClient.post().uri("/api/hospitalizaciones/{id}/evoluciones", hospId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> darAltaHospitalizacion(String hospId, Map<String, Object> payload) {
        return restClient.patch().uri("/api/hospitalizaciones/{id}/alta", hospId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public List<Map<String, Object>> obtenerCarnePortal(String mascotaId) {
        List<Map<String, Object>> res = restClient.get().uri("/api/portal/mascotas/{id}/vacunas", mascotaId)
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return res != null ? res : Collections.emptyList();
    }

    public Map<String, Object> obtenerDocumentosPortal(String mascotaId) {
        return restClient.get().uri("/api/portal/mascotas/{id}/documentos", mascotaId)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public Map<String, Object> reporteClinico(String desde, String hasta) {
        return restClient.get().uri("/api/reportes/resumen?desde={d}&hasta={h}", desde, hasta)
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }
}
