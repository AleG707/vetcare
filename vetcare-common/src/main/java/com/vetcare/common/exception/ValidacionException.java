package com.vetcare.common.exception;

import org.springframework.http.HttpStatus;

/** Error de validación de datos de entrada (400). */
public class ValidacionException extends VetcareException {

	private static final long serialVersionUID = 1L;

	public ValidacionException(String mensaje) {
		super(HttpStatus.BAD_REQUEST, mensaje);
	}
}

