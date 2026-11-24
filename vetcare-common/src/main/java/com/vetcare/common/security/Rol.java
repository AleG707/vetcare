package com.vetcare.common.security;

/**
 * Los 10 roles del sistema VetCare (HU-001).
 * El claim {@code rol} del JWT se convierte en la autoridad {@code ROLE_<ROL>}.
 */
public enum Rol {
	RECEPCIONISTA,
	VETERINARIO,
	AUXILIAR,
	LABORATORIO,
	FARMACIA,
	PELUQUERIA,
	CAJERO,
	PROPIETARIO,
	PROVEEDOR,
	ADMINISTRADOR;

	/** Nombre de la autoridad de Spring Security asociada al rol. */
	public String autoridad() {
		return "ROLE_" + name();
	}
}

