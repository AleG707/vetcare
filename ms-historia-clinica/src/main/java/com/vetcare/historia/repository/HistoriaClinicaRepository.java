package com.vetcare.historia.repository;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import com.vetcare.historia.model.HistoriaClinica;

public interface HistoriaClinicaRepository extends MongoRepository<HistoriaClinica, String> {

	Optional<HistoriaClinica> findByMascotaId(String mascotaId);

	@Query("{ '$or': [ { 'consultas.id': ?0 }, { 'consultas._id': ?0 } ] }")
	Optional<HistoriaClinica> buscarPorConsultaId(String consultaId);

	@Query("{ '$or': [ { 'consultas.ordenesLaboratorio.id': ?0 }, { 'consultas.ordenesLaboratorio._id': ?0 } ] }")
	Optional<HistoriaClinica> buscarPorOrdenLaboratorioId(String ordenId);

	@Query("{ '$or': [ { 'consultas.formulas.id': ?0 }, { 'consultas.formulas._id': ?0 } ] }")
	Optional<HistoriaClinica> buscarPorFormulaId(String formulaId);

	@Query("{ '$or': [ { 'hospitalizaciones.id': ?0 }, { 'hospitalizaciones._id': ?0 } ] }")
	Optional<HistoriaClinica> buscarPorHospitalizacionId(String hospitalizacionId);
}
