package com.vetcare.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Error devuelto por otro microservicio en una llamada REST.
 * Conserva el código HTTP y el mensaje originales para que lleguen intactos al cliente.
 */
public class ServicioRemotoException extends VetcareException {

	private static final long serialVersionUID = 1L;

	public ServicioRemotoException(HttpStatus status, String mensaje) {
		super(status, mensaje);
	}
}

