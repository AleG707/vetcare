package com.vetcare.facturacion.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.vetcare.facturacion.model.Caja;

public interface CajaRepository extends MongoRepository<Caja, String> {

	Optional<Caja> findFirstByAbiertaTrueOrderByFechaAperturaDesc();

	List<Caja> findAllByOrderByFechaAperturaDesc();
}

