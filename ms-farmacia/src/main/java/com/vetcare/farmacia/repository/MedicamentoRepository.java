package com.vetcare.farmacia.repository;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.vetcare.farmacia.model.Medicamento;

public interface MedicamentoRepository extends MongoRepository<Medicamento, String> {

	Optional<Medicamento> findByCodigoIgnoreCase(String codigo);

	boolean existsByCodigoIgnoreCase(String codigo);
}

