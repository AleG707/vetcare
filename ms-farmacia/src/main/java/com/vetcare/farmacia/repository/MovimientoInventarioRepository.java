package com.vetcare.farmacia.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.vetcare.farmacia.model.MovimientoInventario;

public interface MovimientoInventarioRepository extends MongoRepository<MovimientoInventario, String> {

	List<MovimientoInventario> findByMedicamentoIdOrderByFechaDesc(String medicamentoId);
}

