package com.vetcare.agenda.config;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.vetcare.agenda.model.Cita;
import com.vetcare.agenda.model.EstadoCita;
import com.vetcare.agenda.model.HorarioVeterinario;
import com.vetcare.agenda.model.TipoCita;
import com.vetcare.agenda.repository.CitaRepository;
import com.vetcare.agenda.repository.HorarioVeterinarioRepository;
import com.vetcare.agenda.service.AgendaService;

/**
 * Datos semilla de ms-agenda: horario del veterinario V-01 (lunes a viernes de 08:00 a 12:00, 8 cupos, 30 min),
 * horario de peluquería y citas iniciales enlazadas con las mascotas de ms-pacientes.
 */
@Configuration
public class DatosSemillaAgendaConfig {

	private static final Logger log = LoggerFactory.getLogger(DatosSemillaAgendaConfig.class);

	@Bean
	@ConditionalOnProperty(name = "app.datos-semilla", havingValue = "true", matchIfMissing = true)
	CommandLineRunner cargarDatosSemillaAgenda(
			HorarioVeterinarioRepository horarioRepository,
			CitaRepository citaRepository) {
		return args -> {
			if (horarioRepository.count() == 0) {
				horarioRepository.saveAll(List.of(
						HorarioVeterinario.builder()
								.id("HOR-V01")
								.veterinarioId("V-01")
								.veterinarioNombre("Dr. Andrés Pérez")
								.diasSemana(List.of(
										DayOfWeek.MONDAY,
										DayOfWeek.TUESDAY,
										DayOfWeek.WEDNESDAY,
										DayOfWeek.THURSDAY,
										DayOfWeek.FRIDAY))
								.horaInicio(LocalTime.of(8, 0))
								.horaFin(LocalTime.of(12, 0))
								.duracionCitaMin(30)
								.cuposDiarios(8)
								.tipo(TipoCita.CONSULTA)
								.build(),
						HorarioVeterinario.builder()
								.id("HOR-PELU")
								.veterinarioId(AgendaService.ID_PELUQUERIA)
								.veterinarioNombre("Área de Peluquería y Estética")
								.diasSemana(List.of(
										DayOfWeek.MONDAY,
										DayOfWeek.TUESDAY,
										DayOfWeek.WEDNESDAY,
										DayOfWeek.THURSDAY,
										DayOfWeek.FRIDAY,
										DayOfWeek.SATURDAY))
								.horaInicio(LocalTime.of(8, 0))
								.horaFin(LocalTime.of(16, 0))
								.duracionCitaMin(60)
								.cuposDiarios(6)
								.tipo(TipoCita.PELUQUERIA)
								.build()));
				log.info("Datos semilla: horarios de V-01 (8 cupos) y PELUQUERIA (6 cupos) creados");
			}

			if (citaRepository.count() == 0) {
				LocalDate hoy = LocalDate.now();
				citaRepository.saveAll(List.of(
						Cita.builder()
								.id("CITA-001")
								.mascotaId("MASC-001")
								.mascotaNombre("Max")
								.mascotaCodigo("M-0001")
								.propietarioId("P-001")
								.propietarioNombre("María Gómez")
								.propietarioCorreo("propietario@vetcare.com")
								.veterinarioId("V-01")
								.veterinarioNombre("Dr. Andrés Pérez")
								.fecha(hoy)
								.hora(LocalTime.of(9, 0))
								.motivo("Control general y decaimiento")
								.tipo(TipoCita.CONSULTA)
								.estado(EstadoCita.EN_ESPERA)
								.horaLlegada(LocalTime.of(8, 50))
								.facturado(false)
								.build(),
						Cita.builder()
								.id("CITA-002")
								.mascotaId("MASC-002")
								.mascotaNombre("Luna")
								.mascotaCodigo("M-0002")
								.propietarioId("P-001")
								.propietarioNombre("María Gómez")
								.propietarioCorreo("propietario@vetcare.com")
								.veterinarioId("V-01")
								.veterinarioNombre("Dr. Andrés Pérez")
								.fecha(hoy)
								.hora(LocalTime.of(10, 0))
								.motivo("Revisión dermatológica")
								.tipo(TipoCita.CONSULTA)
								.estado(EstadoCita.CONFIRMADA)
								.facturado(false)
								.build(),
						Cita.builder()
								.id("CITA-PELU-001")
								.mascotaId("MASC-002")
								.mascotaNombre("Luna")
								.mascotaCodigo("M-0002")
								.propietarioId("P-001")
								.propietarioNombre("María Gómez")
								.propietarioCorreo("propietario@vetcare.com")
								.veterinarioId(AgendaService.ID_PELUQUERIA)
								.veterinarioNombre("Área de Peluquería y Estética")
								.fecha(hoy)
								.hora(LocalTime.of(11, 0))
								.motivo("Baño medicado y corte de uñas")
								.tipo(TipoCita.PELUQUERIA)
								.estado(EstadoCita.CONFIRMADA)
								.facturado(false)
								.build()));
				log.info("Datos semilla: 3 citas iniciales creadas (CITA-001 EN_ESPERA, CITA-002, CITA-PELU-001)");
			}
		};
	}
}

