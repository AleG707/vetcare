package com.vetcare.common.exception;

import org.springframework.http.HttpStatus;

/** Regla de negocio incumplida (422). */
public class ReglaNegocioException extends VetcareException {

	private static final long serialVersionUID = 1L;

	public ReglaNegocioException(String mensaje) {
		super(HttpStatus.UNPROCESSABLE_CONTENT, mensaje);
	}
}

