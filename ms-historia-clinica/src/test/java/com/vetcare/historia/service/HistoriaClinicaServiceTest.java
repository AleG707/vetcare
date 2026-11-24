package com.vetcare.historia.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vetcare.common.auditoria.AuditoriaService;
import com.vetcare.common.exception.ConflictoException;
import com.vetcare.common.exception.ReglaNegocioException;
import com.vetcare.common.exception.ValidacionException;
import com.vetcare.historia.client.ServiciosRemotosHistoriaClient;
import com.vetcare.historia.dto.AplicarVacunaRequest;
import com.vetcare.historia.dto.EmitirFormulaRequest;
import com.vetcare.historia.dto.EmitirFormulaRequest.ItemFormulaRequest;
import com.vetcare.historia.dto.HospitalizarRequest;
import com.vetcare.historia.dto.SignosVitalesRequest;
import com.vetcare.historia.model.ConsultaMedica;
import com.vetcare.historia.model.EsquemaVacunacion;
import com.vetcare.historia.model.EstadoConsulta;
import com.vetcare.historia.model.EstadoFormula;
import com.vetcare.historia.model.EstadoHospitalizacion;
import com.vetcare.historia.model.FormulaMedica;
import com.vetcare.historia.model.HistoriaClinica;
import com.vetcare.historia.model.Hospitalizacion;
import com.vetcare.historia.model.VacunaAplicada;
import com.vetcare.historia.repository.EsquemaVacunacionRepository;
import com.vetcare.historia.repository.HistoriaClinicaRepository;

/**
 * Pruebas unitarias de RN-01 (vacunación), RN-02 (vigencia y alergias en fórmulas), signos vitales y hospitalización
 * (HU-032, HU-035, HU-037, HU-045, HU-047, HU-077).
 */
@ExtendWith(MockitoExtension.class)
class HistoriaClinicaServiceTest {

	@Mock
	private HistoriaClinicaRepository historiaRepository;

	@Mock
	private EsquemaVacunacionRepository esquemaRepository;

	@Mock
	private ServiciosRemotosHistoriaClient remotosClient;

	@Mock
	private AuditoriaService auditoriaService;

	@InjectMocks
	private HistoriaClinicaService historiaService;

	private HistoriaClinica historiaMax;

	@BeforeEach
	void setUp() {
		ConsultaMedica consultaAbierta = ConsultaMedica.builder()
				.id("CONS-100")
				.citaId("CITA-001")
				.mascotaId("MASC-001")
				.mascotaNombre("Max")
				.veterinarioId("V-01")
				.estado(EstadoConsulta.ABIERTA)
				.build();

		historiaMax = HistoriaClinica.builder()
				.id("HC-MASC-001")
				.mascotaId("MASC-001")
				.mascotaNombre("Max")
				.especie("Canino")
				.alergias(new ArrayList<>(List.of("Penicilina")))
				.consultas(new ArrayList<>(List.of(consultaAbierta)))
				.vacunas(new ArrayList<>())
				.hospitalizaciones(new ArrayList<>())
				.build();
	}

	@Test
	void registrarVacunaCalculaProximaDosisSegunEsquema() {
		// HU-037 Escenario: Calcular próxima dosis (RN-01)
		when(historiaRepository.findByMascotaId("MASC-001")).thenReturn(Optional.of(historiaMax));
		when(esquemaRepository.findByEspecieIgnoreCaseAndVacunaIgnoreCase("Canino", "Múltiple"))
				.thenReturn(Optional.of(EsquemaVacunacion.builder()
						.especie("Canino")
						.vacuna("Múltiple")
						.numeroDosis(3)
						.intervaloDias(21)
						.build()));
		when(historiaRepository.save(any(HistoriaClinica.class))).thenAnswer(inv -> inv.getArgument(0));

		LocalDate fechaAplicacion = LocalDate.of(2026, 11, 10);
		AplicarVacunaRequest req = new AplicarVacunaRequest("Múltiple", 1, "LOT-01", fechaAplicacion);

		VacunaAplicada aplicada = historiaService.registrarVacuna("MASC-001", req);

		assertEquals(LocalDate.of(2026, 12, 1), aplicada.getProximaDosis());
	}

	@Test
	void registrarVacunaFueraDeEsquemaResponde400() {
		// HU-037 Escenario: Vacuna fuera de esquema (RN-01)
		when(historiaRepository.findByMascotaId("MASC-001")).thenReturn(Optional.of(historiaMax));
		when(esquemaRepository.findByEspecieIgnoreCaseAndVacunaIgnoreCase("Canino", "Triple Felina"))
				.thenReturn(Optional.empty());

		AplicarVacunaRequest req = new AplicarVacunaRequest("Triple Felina", 1, "LOT-99", LocalDate.now());

		assertThrows(ValidacionException.class, () -> historiaService.registrarVacuna("MASC-001", req));
	}

	@Test
	void emitirFormulaDetectaAlergiaYExigeConfirmacion() {
		// HU-045 Escenario: Alergia registrada (RN-02)
		when(historiaRepository.buscarPorConsultaId("CONS-100")).thenReturn(Optional.of(historiaMax));

		EmitirFormulaRequest sinConfirmar = new EmitirFormulaRequest(
				List.of(new ItemFormulaRequest("MED-001", "Amoxicilina 250 mg", "250 mg", "Cada 12 h", 7, 14)),
				30,
				false,
				null,
				true);

		assertThrows(ReglaNegocioException.class, () -> historiaService.emitirFormula("CONS-100", sinConfirmar));

		// HU-045 Escenario: Emitir fórmula (con confirmación de alergia)
		when(historiaRepository.save(any(HistoriaClinica.class))).thenAnswer(inv -> inv.getArgument(0));
		EmitirFormulaRequest confirmada = new EmitirFormulaRequest(
				List.of(new ItemFormulaRequest("MED-001", "Amoxicilina 250 mg", "250 mg", "Cada 12 h", 7, 14)),
				30,
				true,
				"Bajo supervisión",
				true);

		FormulaMedica emitida = historiaService.emitirFormula("CONS-100", confirmada);
		assertNotNull(emitida.getId());
		assertEquals(EstadoFormula.VIGENTE, emitida.getEstado());
		assertEquals(LocalDate.now().plusDays(30), emitida.getVigenteHasta());
	}

	@Test
	void signosVitalesFueraDeRangoResponde400() {
		// HU-032 Escenario: Valor fuera de rango
		SignosVitalesRequest reqInvalido = new SignosVitalesRequest(12.5, 60.0, 90, 20);
		assertThrows(ValidacionException.class,
				() -> historiaService.registrarSignosVitales("CONS-100", reqInvalido));
	}

	@Test
	void cerrarConsultaSinDiagnosticoResponde400() {
		// HU-035 Escenario: Cerrar sin diagnóstico
		when(historiaRepository.buscarPorConsultaId("CONS-100")).thenReturn(Optional.of(historiaMax));

		ValidacionException ex = assertThrows(ValidacionException.class,
				() -> historiaService.cerrarConsulta("CONS-100"));
		assertEquals("Diagnóstico obligatorio", ex.getMessage());
	}

	@Test
	void hospitalizarSinCubiculosDisponiblesResponde409() {
		// HU-047 Escenario: Sin cubículo
		when(historiaRepository.findByMascotaId("MASC-001")).thenReturn(Optional.of(historiaMax));

		HistoriaClinica otra = HistoriaClinica.builder()
				.mascotaId("MASC-002")
				.hospitalizaciones(HistoriaClinicaService.CUBICULOS.stream()
						.map(c -> Hospitalizacion.builder()
								.cubiculo(c)
								.estado(EstadoHospitalizacion.ACTIVA)
								.build())
						.toList())
				.build();
		when(historiaRepository.findAll()).thenReturn(List.of(otra));

		HospitalizarRequest req = new HospitalizarRequest("MASC-001", "Deshidratación", null);
		ConflictoException ex = assertThrows(ConflictoException.class, () -> historiaService.hospitalizar(req));
		assertEquals("Sin cubículos disponibles", ex.getMessage());
	}
}

