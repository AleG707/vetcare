package com.vetcare.pacientes.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Documento de mascota (HU-012, HU-015 a HU-019).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "mascotas")
public class Mascota {

	@Id
	private String id;

	@Indexed(unique = true)
	private String codigo;

	private String nombre;

	@Indexed
	private String especie;

	private String raza;

	private String sexo;

	private LocalDate fechaNacimiento;

	private Double pesoKg;

	@Indexed
	private String propietarioId;

	@Builder.Default
	private List<String> alergias = new ArrayList<>();

	@Builder.Default
	private List<String> condicionesCronicas = new ArrayList<>();

	@Builder.Default
	@Indexed
	private EstadoMascota estado = EstadoMascota.ACTIVA;

	private String motivoInactivacion;

	@Builder.Default
	private List<CambioPropietario> historialPropietarios = new ArrayList<>();
}

