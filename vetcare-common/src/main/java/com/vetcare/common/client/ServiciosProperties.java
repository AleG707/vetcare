package com.vetcare.common.client;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * URL de los microservicios (sección {@code services} del application.yml), configurables por variables de
 * entorno: {@code PACIENTES_URL}, {@code AGENDA_URL}, {@code HISTORIA_URL}, {@code FARMACIA_URL} y
 * {@code FACTURACION_URL}.
 */
@ConfigurationProperties(prefix = "services")
public record ServiciosProperties(
		Servicio pacientes,
		Servicio agenda,
		Servicio historia,
		Servicio farmacia,
		Servicio facturacion) {

	public record Servicio(String url) {
	}

	public ServiciosProperties {
		pacientes = porDefecto(pacientes, "http://localhost:8081");
		agenda = porDefecto(agenda, "http://localhost:8082");
		historia = porDefecto(historia, "http://localhost:8083");
		farmacia = porDefecto(farmacia, "http://localhost:8084");
		facturacion = porDefecto(facturacion, "http://localhost:8085");
	}

	private static Servicio porDefecto(Servicio s, String url) {
		return s == null || s.url() == null || s.url().isBlank() ? new Servicio(url) : s;
	}
}

