package com.vetcare.common.exception;

import org.springframework.http.HttpStatus;

/** El recurso solicitado no existe (404). */
public class RecursoNoEncontradoException extends VetcareException {

	private static final long serialVersionUID = 1L;

	public RecursoNoEncontradoException(String mensaje) {
		super(HttpStatus.NOT_FOUND, mensaje);
	}
}

