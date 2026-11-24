package com.vetcare.web.config;

import com.vetcare.common.dto.ErrorRespuesta;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Configuration
public class WebRestClientConfig {

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Bean("pacientesRestClient")
    public RestClient pacientesRestClient(RestClient.Builder builder,
                                          @Value("${services.pacientes:http://localhost:8081}") String baseUrl) {
        return construirCliente(builder, baseUrl);
    }

    @Bean("agendaRestClient")
    public RestClient agendaRestClient(RestClient.Builder builder,
                                       @Value("${services.agenda:http://localhost:8082}") String baseUrl) {
        return construirCliente(builder, baseUrl);
    }

    @Bean("historiaRestClient")
    public RestClient historiaRestClient(RestClient.Builder builder,
                                         @Value("${services.historia:http://localhost:8083}") String baseUrl) {
        return construirCliente(builder, baseUrl);
    }

    @Bean("farmaciaRestClient")
    public RestClient farmaciaRestClient(RestClient.Builder builder,
                                         @Value("${services.farmacia:http://localhost:8084}") String baseUrl) {
        return construirCliente(builder, baseUrl);
    }

    @Bean("facturacionRestClient")
    public RestClient facturacionRestClient(RestClient.Builder builder,
                                            @Value("${services.facturacion:http://localhost:8085}") String baseUrl) {
        return construirCliente(builder, baseUrl);
    }

    private RestClient construirCliente(RestClient.Builder builder, String baseUrl) {
        return builder.clone()
                .baseUrl(baseUrl)
                .requestInterceptor(jwtSessionInterceptor())
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> {
                    int status = response.getStatusCode().value();
                    try {
                        byte[] bodyBytes = response.getBody().readAllBytes();
                        if (bodyBytes.length > 0) {
                            ErrorRespuesta err = jsonMapper.readValue(bodyBytes, ErrorRespuesta.class);
                            if (err != null && err.mensaje() != null) {
                                throw ApiException.fromErrorRespuesta(err);
                            }
                            String raw = new String(bodyBytes, StandardCharsets.UTF_8);
                            throw new ApiException(status, "ERROR_REMOTO", raw, List.of());
                        }
                    } catch (ApiException ex) {
                        throw ex;
                    } catch (Exception ignored) {
                    }
                    throw new ApiException(status, "ERROR_HTTP_" + status,
                            "Error de comunicación con el servicio (" + status + ")", List.of());
                })
                .build();
    }

    private ClientHttpRequestInterceptor jwtSessionInterceptor() {
        return (request, body, execution) -> {
            if (!request.getHeaders().containsHeader(HttpHeaders.AUTHORIZATION)) {
                ServletRequestAttributes attrs =
                        (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
                if (attrs != null) {
                    HttpServletRequest servletRequest = attrs.getRequest();
                    HttpSession session = servletRequest.getSession(false);
                    if (session != null) {
                        Object obj = session.getAttribute(UsuarioSesion.SESSION_ATTR);
                        if (obj instanceof UsuarioSesion usuarioSesion && usuarioSesion.token() != null) {
                            request.getHeaders().setBearerAuth(usuarioSesion.token());
                        }
                    }
                }
            }
            return execution.execute(request, body);
        };
    }
}

