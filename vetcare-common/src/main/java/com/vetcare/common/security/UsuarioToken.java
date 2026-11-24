package com.vetcare.common.security;

/**
 * Datos del usuario autenticado, tomados de los claims del JWT.
 *
 * @param id            id del usuario (claim {@code sub})
 * @param correo        correo del usuario
 * @param nombre        nombre del usuario
 * @param rol           rol del usuario
 * @param propietarioId id del propietario (solo rol PROPIETARIO)
 * @param proveedorId   id del proveedor (solo rol PROVEEDOR)
 */
public record UsuarioToken(
		String id,
		String correo,
		String nombre,
		Rol rol,
		String propietarioId,
		String proveedorId) {

	public boolean esAdministrador() {
		return rol == Rol.ADMINISTRADOR;
	}

	/** Texto para auditoría y campos "responsable". */
	public String descripcion() {
		return nombre != null ? nombre + " <" + correo + ">" : correo;
	}
}

