package com.vetcare.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

/**
 * Swagger / OpenAPI con esquema de seguridad Bearer (HU-010, HU-020): el botón "Authorize" permite pegar el
 * token obtenido en {@code POST /api/auth/login}.
 */
@Configuration
public class OpenApiConfig {

	private static final String ESQUEMA = "bearerAuth";

	@Bean
	OpenAPI vetcareOpenApi(@Value("${spring.application.name:vetcare}") String nombre,
			@Value("${app.descripcion:API REST de VetCare}") String descripcion) {
		return new OpenAPI()
				.info(new Info().title("VetCare - " + nombre).version("1.0").description(descripcion))
				.addSecurityItem(new SecurityRequirement().addList(ESQUEMA))
				.components(new Components().addSecuritySchemes(ESQUEMA, new SecurityScheme()
						.name(ESQUEMA)
						.type(SecurityScheme.Type.HTTP)
						.scheme("bearer")
						.bearerFormat("JWT")
						.description("Token JWT obtenido en POST /api/auth/login (ms-pacientes)")));
	}
}

