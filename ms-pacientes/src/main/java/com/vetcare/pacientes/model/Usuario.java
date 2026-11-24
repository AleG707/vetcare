package com.vetcare.pacientes.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.vetcare.common.security.Rol;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Documento de usuario del sistema (HU-001 a HU-006).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "usuarios")
public class Usuario {

	@Id
	private String id;

	private String nombre;

	@Indexed(unique = true)
	private String correo;

	private String contrasenaHash;

	@Indexed
	private Rol rol;

	@Builder.Default
	private boolean activo = true;

	/** Si el rol es PROPIETARIO, enlaza al documento Propietario. */
	private String propietarioId;

	/** Si el rol es PROVEEDOR, enlaza al documento Proveedor en ms-farmacia. */
	private String proveedorId;
}

