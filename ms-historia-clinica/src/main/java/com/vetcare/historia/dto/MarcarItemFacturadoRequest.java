package com.vetcare.historia.dto;

public record MarcarItemFacturadoRequest(Boolean facturado) {

	public boolean valorEfectivo() {
		return facturado == null || facturado;
	}
}

