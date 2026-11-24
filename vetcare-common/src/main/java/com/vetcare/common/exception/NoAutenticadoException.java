package com.vetcare.common.exception;

import org.springframework.http.HttpStatus;

/** Credenciales inválidas o usuario inactivo (401). */
public class NoAutenticadoException extends VetcareException {

	private static final long serialVersionUID = 1L;

	public NoAutenticadoException(String mensaje) {
		super(HttpStatus.UNAUTHORIZED, mensaje);
	}
}

