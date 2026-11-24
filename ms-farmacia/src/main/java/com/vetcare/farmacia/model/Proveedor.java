package com.vetcare.farmacia.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Proveedor de medicamentos e insumos (HU-057).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "proveedores")
public class Proveedor {

	@Id
	private String id;

	@Indexed(unique = true)
	private String nit;

	private String nombre;

	private String contacto;

	private String telefono;

	private String correo;

	@Builder.Default
	private boolean activo = true;
}

