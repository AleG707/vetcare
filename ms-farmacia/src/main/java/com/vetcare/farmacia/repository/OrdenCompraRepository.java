package com.vetcare.farmacia.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.vetcare.farmacia.model.OrdenCompra;

public interface OrdenCompraRepository extends MongoRepository<OrdenCompra, String> {

	List<OrdenCompra> findByProveedorIdOrderByFechaCreacionDesc(String proveedorId);
}

