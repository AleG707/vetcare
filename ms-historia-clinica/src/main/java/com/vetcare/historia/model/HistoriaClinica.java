package com.vetcare.historia.model;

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
 * Documento principal de historia clínica: un único documento por mascota con listas embebidas
 * (HU-031 a HU-050).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "historias_clinicas")
public class HistoriaClinica {

	@Id
	private String id;

	@Indexed(unique = true)
	private String mascotaId;

	private String mascotaNombre;

	private String mascotaCodigo;

	private String especie;

	private String raza;

	private String propietarioId;

	private String propietarioNombre;

	private String propietarioTelefono;

	@Builder.Default
	private List<String> alergias = new ArrayList<>();

	@Builder.Default
	private List<String> condicionesCronicas = new ArrayList<>();

	@Builder.Default
	private List<ConsultaMedica> consultas = new ArrayList<>();

	@Builder.Default
	private List<VacunaAplicada> vacunas = new ArrayList<>();

	@Builder.Default
	private List<Hospitalizacion> hospitalizaciones = new ArrayList<>();

	@Builder.Default
	private List<AdjuntoClinico> adjuntos = new ArrayList<>();
}

