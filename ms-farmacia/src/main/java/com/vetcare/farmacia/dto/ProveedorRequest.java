package com.vetcare.farmacia.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Registro de proveedor de medicamentos e insumos (HU-057).
 */
public record ProveedorRequest(
		@NotBlank(message = "es obligatorio")
		String nit,

		@NotBlank(message = "es obligatorio")
		String nombre,

		@NotBlank(message = "es obligatorio")
		String contacto,

		String telefono,

		String correo) {
}

