package com.vetcare.farmacia.dto;

import com.vetcare.farmacia.model.Proveedor;

public record ProveedorResponse(
		String id,
		String nit,
		String nombre,
		String contacto,
		String telefono,
		String correo,
		boolean activo) {

	public static ProveedorResponse de(Proveedor p) {
		return new ProveedorResponse(
				p.getId(),
				p.getNit(),
				p.getNombre(),
				p.getContacto(),
				p.getTelefono(),
				p.getCorreo(),
				p.isActivo());
	}
}

