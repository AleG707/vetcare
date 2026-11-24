package com.vetcare.pacientes.dto;

import com.vetcare.common.security.Rol;
import com.vetcare.pacientes.model.Usuario;

public record UsuarioResponse(
		String id,
		String nombre,
		String correo,
		Rol rol,
		boolean activo,
		String propietarioId,
		String proveedorId) {

	public static UsuarioResponse de(Usuario u) {
		return new UsuarioResponse(
				u.getId(),
				u.getNombre(),
				u.getCorreo(),
				u.getRol(),
				u.isActivo(),
				u.getPropietarioId(),
				u.getProveedorId());
	}
}

