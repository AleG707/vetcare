package com.vetcare.common.exception;

import org.springframework.http.HttpStatus;

/** Operación no permitida para el usuario autenticado (403), p. ej. datos de otro propietario. */
public class AccesoDenegadoException extends VetcareException {

	private static final long serialVersionUID = 1L;

	public AccesoDenegadoException(String mensaje) {
		super(HttpStatus.FORBIDDEN, mensaje);
	}
}

