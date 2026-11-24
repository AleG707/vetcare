package com.vetcare.pacientes.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import com.vetcare.pacientes.model.Propietario;

public interface PropietarioRepository extends MongoRepository<Propietario, String> {

	Optional<Propietario> findByDocumento(String documento);

	boolean existsByDocumento(String documento);

	boolean existsByDocumentoAndIdNot(String documento, String id);

	@Query("{ '$or': [ { 'documento': { '$regex': ?0, '$options': 'i' } }, { 'nombre': { '$regex': ?0, '$options': 'i' } } ] }")
	Page<Propietario> buscarPorDocumentoONombre(String q, Pageable pageable);
}

