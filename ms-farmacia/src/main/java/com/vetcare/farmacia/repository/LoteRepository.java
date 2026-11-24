package com.vetcare.farmacia.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.vetcare.farmacia.model.Lote;

public interface LoteRepository extends MongoRepository<Lote, String> {

	List<Lote> findByMedicamentoIdOrderByFechaVencimientoAsc(String medicamentoId);

	List<Lote> findByFechaVencimientoBetweenAndCantidadGreaterThanOrderByFechaVencimientoAsc(
			LocalDate desde, LocalDate hasta, int cantidadMinima);
}

