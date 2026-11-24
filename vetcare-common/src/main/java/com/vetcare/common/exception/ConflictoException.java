package com.vetcare.common.exception;

import org.springframework.http.HttpStatus;

/** Conflicto de estado o duplicado (409). */
public class ConflictoException extends VetcareException {

	private static final long serialVersionUID = 1L;

	public ConflictoException(String mensaje) {
		super(HttpStatus.CONFLICT, mensaje);
	}
}

