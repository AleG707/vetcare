package com.vetcare.common.client;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.RestClient;

import com.vetcare.common.dto.ErrorRespuesta;
import com.vetcare.common.exception.ServicioRemotoException;
import com.vetcare.common.security.JwtService;
import com.vetcare.common.security.UsuarioActual;

import tools.jackson.databind.json.JsonMapper;

/**
 * Clientes REST entre microservicios.
 * <ul>
 * <li>Propaga el encabezado {@code Authorization} del request actual. Si no hay usuario en contexto (datos
 * semilla, tareas programadas) usa un token técnico del sistema.</li>
 * <li>Convierte las respuestas de error de otros servicios ({@link ErrorRespuesta}) en
 * {@link ServicioRemotoException} con el mismo código y mensaje.</li>
 * </ul>
 */
@Configuration
@EnableConfigurationProperties(ServiciosProperties.class)
public class RestClientConfig {

	@Bean
	ClientHttpRequestInterceptor propagacionToken(JwtService jwtService) {
		return (request, body, execution) -> {
			if (!request.getHeaders().containsHeader(HttpHeaders.AUTHORIZATION)) {
				String token = UsuarioActual.tokenActual().orElseGet(jwtService::generarTokenSistema);
				request.getHeaders().setBearerAuth(token);
			}
			return execution.execute(request, body);
		};
	}

	@Bean
	ServiciosClientes serviciosClientes(RestClient.Builder builder, ServiciosProperties propiedades,
			ClientHttpRequestInterceptor propagacionToken, JsonMapper jsonMapper) {
		RestClient.Builder base = builder
				.requestInterceptor(propagacionToken)
				.defaultStatusHandler(HttpStatusCode::isError, (req, res) -> {
					throw convertirError(res, jsonMapper);
				});
		return new ServiciosClientes(
				base.clone().baseUrl(propiedades.pacientes().url()).build(),
				base.clone().baseUrl(propiedades.agenda().url()).build(),
				base.clone().baseUrl(propiedades.historia().url()).build(),
				base.clone().baseUrl(propiedades.farmacia().url()).build(),
				base.clone().baseUrl(propiedades.facturacion().url()).build());
	}

	static ServicioRemotoException convertirError(ClientHttpResponse res, JsonMapper jsonMapper)
			throws IOException {
		HttpStatus status = HttpStatus.resolve(res.getStatusCode().value());
		if (status == null) {
			status = HttpStatus.BAD_GATEWAY;
		}
		String mensaje = status.getReasonPhrase();
		try (InputStream cuerpo = res.getBody()) {
			String texto = new String(cuerpo.readAllBytes(), StandardCharsets.UTF_8);
			if (!texto.isBlank()) {
				ErrorRespuesta error = jsonMapper.readValue(texto, ErrorRespuesta.class);
				if (error.mensaje() != null) {
					mensaje = error.mensaje();
				}
			}
		} catch (RuntimeException e) {
			// El cuerpo no tiene el formato ErrorRespuesta: se conserva el texto del código HTTP.
		}
		return new ServicioRemotoException(status, mensaje);
	}
}

