package com.vetcare.agenda.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.vetcare.agenda.model.Cita;
import com.vetcare.agenda.model.EstadoCita;
import com.vetcare.agenda.model.TipoCita;

public interface CitaRepository extends MongoRepository<Cita, String> {

	List<Cita> findByVeterinarioIdAndFechaOrderByHoraAsc(String veterinarioId, LocalDate fecha);

	List<Cita> findByFechaOrderByHoraAsc(LocalDate fecha);

	List<Cita> findByVeterinarioIdOrderByFechaDescHoraAsc(String veterinarioId);

	List<Cita> findByTipoOrderByFechaDescHoraAsc(TipoCita tipo);

	List<Cita> findByTipoAndFechaOrderByHoraAsc(TipoCita tipo, LocalDate fecha);

	List<Cita> findByPropietarioIdOrderByFechaDescHoraAsc(String propietarioId);

	List<Cita> findByMascotaIdOrderByFechaDescHoraAsc(String mascotaId);

	List<Cita> findByMascotaIdAndTipoAndEstadoAndFacturadoFalse(String mascotaId, TipoCita tipo, EstadoCita estado);

	List<Cita> findByFechaBetween(LocalDate desde, LocalDate hasta);

	List<Cita> findByFechaAndEstadoAndRecordatorioEnviadoFalse(LocalDate fecha, EstadoCita estado);
}

