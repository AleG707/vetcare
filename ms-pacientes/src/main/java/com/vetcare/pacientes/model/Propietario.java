package com.vetcare.pacientes.model;

import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Documento de propietario de mascotas (HU-011, HU-013, HU-014).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "propietarios")
public class Propietario {

	@Id
	private String id;

	@Indexed(unique = true)
	private String documento;

	@Indexed
	private String nombre;

	private String telefono;

	private String correo;

	private String direccion;

	private LocalDateTime fechaRegistro;

	private LocalDateTime fechaModificacion;
}

