package com.vetcare.historia.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.vetcare.historia.model.EsquemaVacunacion;

public interface EsquemaVacunacionRepository extends MongoRepository<EsquemaVacunacion, String> {

	List<EsquemaVacunacion> findByEspecieIgnoreCase(String especie);

	Optional<EsquemaVacunacion> findByEspecieIgnoreCaseAndVacunaIgnoreCase(String especie, String vacuna);
}

