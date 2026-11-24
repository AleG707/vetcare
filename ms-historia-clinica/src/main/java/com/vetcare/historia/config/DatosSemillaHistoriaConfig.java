package com.vetcare.historia.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.vetcare.historia.model.ConsultaMedica;
import com.vetcare.historia.model.EsquemaVacunacion;
import com.vetcare.historia.model.EstadoConsulta;
import com.vetcare.historia.model.EstadoFormula;
import com.vetcare.historia.model.EstadoOrdenLaboratorio;
import com.vetcare.historia.model.FormulaMedica;
import com.vetcare.historia.model.HistoriaClinica;
import com.vetcare.historia.model.ItemFormula;
import com.vetcare.historia.model.OrdenLaboratorio;
import com.vetcare.historia.model.PrioridadOrden;
import com.vetcare.historia.model.SignosVitales;
import com.vetcare.historia.model.VacunaAplicada;
import com.vetcare.historia.repository.EsquemaVacunacionRepository;
import com.vetcare.historia.repository.HistoriaClinicaRepository;

/**
 * Datos semilla de ms-historia-clinica:
 * - Esquema canino (Rabia: 1 dosis cada 365 días; Múltiple: 3 dosis cada 21 días) y felino (Triple Felina: 3 dosis cada 21 días).
 * - Historias clínicas de MASC-001 (Max), MASC-002 (Luna) y MASC-003 (Milo) con fórmula vigente FORM-001 y alertas de vacunas.
 */
@Configuration
public class DatosSemillaHistoriaConfig {

	private static final Logger log = LoggerFactory.getLogger(DatosSemillaHistoriaConfig.class);

	@Bean
	@ConditionalOnProperty(name = "app.datos-semilla", havingValue = "true", matchIfMissing = true)
	CommandLineRunner cargarDatosSemillaHistoria(
			EsquemaVacunacionRepository esquemaRepository,
			HistoriaClinicaRepository historiaRepository) {
		return args -> {
			if (esquemaRepository.count() == 0) {
				esquemaRepository.saveAll(List.of(
						EsquemaVacunacion.builder()
								.id("ESQ-CAN-RABIA")
								.especie("Canino")
								.vacuna("Rabia")
								.numeroDosis(1)
								.intervaloDias(365)
								.build(),
						EsquemaVacunacion.builder()
								.id("ESQ-CAN-MULTIPLE")
								.especie("Canino")
								.vacuna("Múltiple")
								.numeroDosis(3)
								.intervaloDias(21)
								.build(),
						EsquemaVacunacion.builder()
								.id("ESQ-FEL-TRIPLE")
								.especie("Felino")
								.vacuna("Triple Felina")
								.numeroDosis(3)
								.intervaloDias(21)
								.build()));
				log.info("Datos semilla: esquemas de vacunación creados (Rabia, Múltiple, Triple Felina)");
			}

			if (historiaRepository.count() == 0) {
				LocalDate hoy = LocalDate.now();
				LocalDateTime haceDosDias = LocalDateTime.now().minusDays(2);

				FormulaMedica formulaSemilla = FormulaMedica.builder()
						.id("FORM-001")
						.consultaId("CONS-001")
						.mascotaId("MASC-001")
						.mascotaNombre("Max")
						.veterinarioId("V-01")
						.veterinarioNombre("Dr. Andrés Pérez")
						.items(new ArrayList<>(List.of(
								ItemFormula.builder()
										.medicamentoId("MED-002")
										.nombre("Meloxicam 2 mg")
										.dosis("1 tableta")
										.frecuencia("Cada 24 horas")
										.duracionDias(5)
										.cantidad(5)
										.cantidadDespachada(0)
										.build())))
						.fechaEmision(hoy.minusDays(2))
						.vigenteHasta(hoy.plusDays(28))
						.estado(EstadoFormula.VIGENTE)
						.observaciones("Administrar con alimento")
						.publicado(true)
						.build();

				OrdenLaboratorio ordenSemilla = OrdenLaboratorio.builder()
						.id("LAB-001")
						.consultaId("CONS-001")
						.mascotaId("MASC-001")
						.mascotaNombre("Max")
						.examen("Hemograma completo")
						.prioridad(PrioridadOrden.URGENTE)
						.estado(EstadoOrdenLaboratorio.PENDIENTE)
						.fechaSolicitud(haceDosDias)
						.publicado(true)
						.facturado(false)
						.build();

				ConsultaMedica consultaPrevMax = ConsultaMedica.builder()
						.id("CONS-001")
						.citaId("CITA-000")
						.mascotaId("MASC-001")
						.mascotaNombre("Max")
						.veterinarioId("V-01")
						.veterinarioNombre("Dr. Andrés Pérez")
						.fecha(haceDosDias)
						.signosVitales(SignosVitales.builder()
								.pesoKg(14.5)
								.temperatura(38.6)
								.frecuenciaCardiaca(92)
								.frecuenciaRespiratoria(24)
								.responsable("Camila Rojas (Auxiliar)")
								.fechaRegistro(haceDosDias)
								.build())
						.anamnesis("Control preventivo y dolor articular leve")
						.examenFisico("Mucosas rosadas, hidratado, leve sensibilidad en miembro posterior")
						.diagnostico("Inflamación articular leve")
						.plan("Analgésico por 5 días y hemograma de control")
						.estado(EstadoConsulta.CERRADA)
						.facturado(false)
						.ordenesLaboratorio(new ArrayList<>(List.of(ordenSemilla)))
						.formulas(new ArrayList<>(List.of(formulaSemilla)))
						.build();

				HistoriaClinica hcMax = HistoriaClinica.builder()
						.id("HC-MASC-001")
						.mascotaId("MASC-001")
						.mascotaNombre("Max")
						.mascotaCodigo("M-0001")
						.especie("Canino")
						.raza("Criollo")
						.propietarioId("P-001")
						.propietarioNombre("María Gómez")
						.propietarioTelefono("3001234567")
						.alergias(new ArrayList<>(List.of("Penicilina")))
						.condicionesCronicas(new ArrayList<>())
						.consultas(new ArrayList<>(List.of(consultaPrevMax)))
						.vacunas(new ArrayList<>(List.of(
								VacunaAplicada.builder()
										.id("VAC-001")
										.vacuna("Múltiple")
										.dosis(1)
										.lote("LOT-VAC-10")
										.fechaAplicacion(hoy.minusDays(16))
										.proximaDosis(hoy.plusDays(5))
										.veterinarioId("V-01")
										.veterinarioNombre("Dr. Andrés Pérez")
										.build())))
						.build();

				HistoriaClinica hcLuna = HistoriaClinica.builder()
						.id("HC-MASC-002")
						.mascotaId("MASC-002")
						.mascotaNombre("Luna")
						.mascotaCodigo("M-0002")
						.especie("Canino")
						.raza("Golden Retriever")
						.propietarioId("P-001")
						.propietarioNombre("María Gómez")
						.propietarioTelefono("3001234567")
						.alergias(new ArrayList<>())
						.condicionesCronicas(new ArrayList<>(List.of("Dermatitis atópica")))
						.vacunas(new ArrayList<>(List.of(
								VacunaAplicada.builder()
										.id("VAC-002")
										.vacuna("Rabia")
										.dosis(1)
										.lote("LOT-RAB-09")
										.fechaAplicacion(hoy.minusDays(370))
										.proximaDosis(hoy.minusDays(5))
										.veterinarioId("V-01")
										.veterinarioNombre("Dr. Andrés Pérez")
										.build())))
						.build();

				HistoriaClinica hcMilo = HistoriaClinica.builder()
						.id("HC-MASC-003")
						.mascotaId("MASC-003")
						.mascotaNombre("Milo")
						.mascotaCodigo("M-0003")
						.especie("Felino")
						.raza("Siamés")
						.propietarioId("P-002")
						.propietarioNombre("Carlos Rodríguez")
						.propietarioTelefono("3159876543")
						.build();

				historiaRepository.saveAll(List.of(hcMax, hcLuna, hcMilo));
				log.info("Datos semilla: 3 historias clínicas creadas con consulta CONS-001 y fórmula FORM-001");
			}
		};
	}
}

