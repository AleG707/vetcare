package com.vetcare.agenda.dto;

public record MarcarFacturadoRequest(Boolean facturado) {

	public boolean valorEfectivo() {
		return facturado == null || facturado;
	}
}

