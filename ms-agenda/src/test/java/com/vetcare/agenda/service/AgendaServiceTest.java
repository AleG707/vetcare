package com.vetcare.agenda.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vetcare.agenda.client.PacientesClient;
import com.vetcare.agenda.client.PacientesClient.DatosMascota;
import com.vetcare.agenda.dto.AgendarCitaRequest;
import com.vetcare.agenda.dto.CitaResponse;
import com.vetcare.agenda.dto.HorarioVeterinarioRequest;
import com.vetcare.agenda.dto.ReprogramarOCancelarCitaRequest;
import com.vetcare.agenda.model.Cita;
import com.vetcare.agenda.model.EstadoCita;
import com.vetcare.agenda.model.HorarioVeterinario;
import com.vetcare.agenda.model.TipoCita;
import com.vetcare.agenda.repository.CitaRepository;
import com.vetcare.agenda.repository.HorarioVeterinarioRepository;
import com.vetcare.common.auditoria.AuditoriaService;
import com.vetcare.common.exception.ConflictoException;
import com.vetcare.common.exception.ValidacionException;

/**
 * Pruebas unitarias de la regla de negocio RN-03 (cupos por veterinario) y gestión de citas (HU-021 a HU-028, HU-077).
 */
@ExtendWith(MockitoExtension.class)
class AgendaServiceTest {

	@Mock
	private HorarioVeterinarioRepository horarioRepository;

	@Mock
	private CitaRepository citaRepository;

	@Mock
	private PacientesClient pacientesClient;

	@Mock
	private AuditoriaService auditoriaService;

	@InjectMocks
	private AgendaService agendaService;

	private HorarioVeterinario horarioVet;
	private LocalDate jueves;

	@BeforeEach
	void setUp() {
		jueves = LocalDate.of(2026, 11, 12); // Jueves 12/11/2026 del escenario Gherkin
		horarioVet = HorarioVeterinario.builder()
				.id("HOR-V01")
				.veterinarioId("V-01")
				.veterinarioNombre("Dr. Andrés Pérez")
				.diasSemana(List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
						DayOfWeek.THURSDAY, DayOfWeek.FRIDAY))
				.horaInicio(LocalTime.of(8, 0))
				.horaFin(LocalTime.of(12, 0))
				.duracionCitaMin(30)
				.cuposDiarios(8)
				.tipo(TipoCita.CONSULTA)
				.build();
	}

	@Test
	void configurarHorarioInvalidoRechazaCon400() {
		// HU-021 Escenario: Cupos inválidos
		HorarioVeterinarioRequest reqSinCupos = new HorarioVeterinarioRequest(
				"Dr. Andrés Pérez",
				List.of(DayOfWeek.MONDAY),
				LocalTime.of(12, 0),
				LocalTime.of(8, 0),
				30,
				0,
				TipoCita.CONSULTA);

		assertThrows(ValidacionException.class, () -> agendaService.configurarHorario("V-01", reqSinCupos));
	}

	@Test
	void agendarCitaConCupoDisponible() {
		// HU-022 Escenario: Cita con cupo
		when(pacientesClient.validarYObtenerMascotaActiva("MASC-001"))
				.thenReturn(new DatosMascota("MASC-001", "M-0001", "Max", "ACTIVA", "P-001", "María Gómez", "m@v.com"));
		when(horarioRepository.findByVeterinarioId("V-01")).thenReturn(Optional.of(horarioVet));
		when(citaRepository.findByVeterinarioIdAndFechaOrderByHoraAsc("V-01", jueves)).thenReturn(List.of());
		when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> {
			Cita c = inv.getArgument(0);
			c.setId("CITA-100");
			return c;
		});

		AgendarCitaRequest req = new AgendarCitaRequest(
				"MASC-001", "V-01", jueves, LocalTime.of(9, 0), "Control general", TipoCita.CONSULTA);
		CitaResponse resp = agendaService.agendarCita(req, false);

		assertEquals(EstadoCita.CONFIRMADA, resp.estado());
		assertEquals("MASC-001", resp.mascotaId());
		verify(citaRepository).save(any(Cita.class));
	}

	@Test
	void agendarCitaSinCuposResponde409() {
		// HU-022 Escenario: Sin cupo
		when(pacientesClient.validarYObtenerMascotaActiva("MASC-001"))
				.thenReturn(new DatosMascota("MASC-001", "M-0001", "Max", "ACTIVA", "P-001", "María Gómez", "m@v.com"));
		when(horarioRepository.findByVeterinarioId("V-01")).thenReturn(Optional.of(horarioVet));

		// Ya tiene 8 citas confirmadas ese día
		List<Cita> ochoCitas = List.of(
				Cita.builder().id("1").hora(LocalTime.of(8, 0)).estado(EstadoCita.CONFIRMADA).build(),
				Cita.builder().id("2").hora(LocalTime.of(8, 30)).estado(EstadoCita.CONFIRMADA).build(),
				Cita.builder().id("3").hora(LocalTime.of(9, 0)).estado(EstadoCita.CONFIRMADA).build(),
				Cita.builder().id("4").hora(LocalTime.of(9, 30)).estado(EstadoCita.CONFIRMADA).build(),
				Cita.builder().id("5").hora(LocalTime.of(10, 0)).estado(EstadoCita.CONFIRMADA).build(),
				Cita.builder().id("6").hora(LocalTime.of(10, 30)).estado(EstadoCita.CONFIRMADA).build(),
				Cita.builder().id("7").hora(LocalTime.of(11, 0)).estado(EstadoCita.CONFIRMADA).build(),
				Cita.builder().id("8").hora(LocalTime.of(11, 30)).estado(EstadoCita.CONFIRMADA).build());
		when(citaRepository.findByVeterinarioIdAndFechaOrderByHoraAsc("V-01", jueves)).thenReturn(ochoCitas);

		horarioVet.setHoraFin(LocalTime.of(13, 0)); // Hay franja a las 12:00 pero ya usó los 8 cupos diarios
		AgendarCitaRequest req = new AgendarCitaRequest(
				"MASC-001", "V-01", jueves, LocalTime.of(12, 0), "Urgencia", TipoCita.CONSULTA);

		ConflictoException ex = assertThrows(ConflictoException.class, () -> agendaService.agendarCita(req, false));
		assertEquals("Sin cupos disponibles", ex.getMessage());
	}

	@Test
	void agendarCitaEnFranjaOcupadaResponde409() {
		// HU-022 Escenario: Franja ocupada
		when(pacientesClient.validarYObtenerMascotaActiva("MASC-001"))
				.thenReturn(new DatosMascota("MASC-001", "M-0001", "Max", "ACTIVA", "P-001", "María Gómez", "m@v.com"));
		when(horarioRepository.findByVeterinarioId("V-01")).thenReturn(Optional.of(horarioVet));
		when(citaRepository.findByVeterinarioIdAndFechaOrderByHoraAsc("V-01", jueves))
				.thenReturn(List.of(Cita.builder().id("C-1").hora(LocalTime.of(9, 0)).estado(EstadoCita.CONFIRMADA).build()));

		AgendarCitaRequest req = new AgendarCitaRequest(
				"MASC-001", "V-01", jueves, LocalTime.of(9, 0), "Vacunación", TipoCita.CONSULTA);

		ConflictoException ex = assertThrows(ConflictoException.class, () -> agendaService.agendarCita(req, false));
		assertEquals("Franja no disponible", ex.getMessage());
	}

	@Test
	void cancelarCitaSinMotivoResponde400YConMotivoCancela() {
		// HU-025 Escenario: Cancelar sin motivo
		Cita existente = Cita.builder()
				.id("CITA-01")
				.mascotaId("MASC-001")
				.veterinarioId("V-01")
				.fecha(jueves)
				.hora(LocalTime.of(9, 0))
				.estado(EstadoCita.CONFIRMADA)
				.build();
		when(citaRepository.findById("CITA-01")).thenReturn(Optional.of(existente));

		ReprogramarOCancelarCitaRequest sinMotivo = new ReprogramarOCancelarCitaRequest(
				null, null, null, true, EstadoCita.CANCELADA, " ");
		assertThrows(ValidacionException.class, () -> agendaService.reprogramarOCancelar("CITA-01", sinMotivo));

		// HU-025 Escenario: Cancelar cita
		when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));
		ReprogramarOCancelarCitaRequest conMotivo = new ReprogramarOCancelarCitaRequest(
				null, null, null, true, EstadoCita.CANCELADA, "Propietario no puede asistir");
		CitaResponse cancelada = agendaService.reprogramarOCancelar("CITA-01", conMotivo);

		assertEquals(EstadoCita.CANCELADA, cancelada.estado());
		assertEquals("Propietario no puede asistir", cancelada.motivoCancelacion());
	}
}

