package com.vetcare.farmacia.repository;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.vetcare.farmacia.model.Proveedor;

public interface ProveedorRepository extends MongoRepository<Proveedor, String> {

	Optional<Proveedor> findByNit(String nit);

	boolean existsByNit(String nit);
}

