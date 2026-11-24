package com.vetcare.agenda.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.vetcare.agenda.model.HorarioVeterinario;
import com.vetcare.agenda.model.TipoCita;

public interface HorarioVeterinarioRepository extends MongoRepository<HorarioVeterinario, String> {

	Optional<HorarioVeterinario> findByVeterinarioId(String veterinarioId);

	List<HorarioVeterinario> findByTipo(TipoCita tipo);
}

