package com.vetcare.pacientes.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.vetcare.pacientes.model.EstadoMascota;
import com.vetcare.pacientes.model.Mascota;

public interface MascotaRepository extends MongoRepository<Mascota, String> {

	Optional<Mascota> findByCodigo(String codigo);

	List<Mascota> findByPropietarioId(String propietarioId);

	List<Mascota> findByPropietarioIdAndEstado(String propietarioId, EstadoMascota estado);

	List<Mascota> findByEstado(EstadoMascota estado);
}

