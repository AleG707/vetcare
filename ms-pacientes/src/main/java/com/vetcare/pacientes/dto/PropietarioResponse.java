package com.vetcare.pacientes.dto;

import java.time.LocalDateTime;

import com.vetcare.pacientes.model.Propietario;

public record PropietarioResponse(
		String id,
		String documento,
		String nombre,
		String telefono,
		String correo,
		String direccion,
		LocalDateTime fechaRegistro,
		LocalDateTime fechaModificacion) {

	public static PropietarioResponse de(Propietario p) {
		return new PropietarioResponse(
				p.getId(),
				p.getDocumento(),
				p.getNombre(),
				p.getTelefono(),
				p.getCorreo(),
				p.getDireccion(),
				p.getFechaRegistro(),
				p.getFechaModificacion());
	}
}

