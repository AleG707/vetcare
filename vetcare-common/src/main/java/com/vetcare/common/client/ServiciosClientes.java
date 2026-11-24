package com.vetcare.common.client;

import org.springframework.web.client.RestClient;

/**
 * Un {@link RestClient} preconfigurado por microservicio (URL base, propagación del token y manejo de errores).
 */
public record ServiciosClientes(
		RestClient pacientes,
		RestClient agenda,
		RestClient historia,
		RestClient farmacia,
		RestClient facturacion) {
}

