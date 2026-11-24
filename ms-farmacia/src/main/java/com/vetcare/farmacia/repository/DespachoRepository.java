package com.vetcare.farmacia.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.vetcare.farmacia.model.Despacho;

public interface DespachoRepository extends MongoRepository<Despacho, String> {

	List<Despacho> findByMascotaIdAndFacturadoFalse(String mascotaId);

	List<Despacho> findByFechaBetween(LocalDateTime desde, LocalDateTime hasta);
}

