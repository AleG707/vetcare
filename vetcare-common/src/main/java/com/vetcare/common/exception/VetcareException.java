package com.vetcare.common.exception;

import org.springframework.http.HttpStatus;

import lombok.Getter;

/**
 * Excepción base de VetCare: lleva el código HTTP con el que debe responderse.
 */
@Getter
public class VetcareException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	private final HttpStatus status;

	public VetcareException(HttpStatus status, String mensaje) {
		super(mensaje);
		this.status = status;
	}
}

