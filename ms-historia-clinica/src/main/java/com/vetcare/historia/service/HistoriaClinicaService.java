package com.vetcare.historia.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.vetcare.common.auditoria.AuditoriaService;
import com.vetcare.common.exception.AccesoDenegadoException;
import com.vetcare.common.exception.ConflictoException;
import com.vetcare.common.exception.RecursoNoEncontradoException;
import com.vetcare.common.exception.ReglaNegocioException;
import com.vetcare.common.exception.ValidacionException;
import com.vetcare.common.exception.VetcareException;
import com.vetcare.common.security.Rol;
import com.vetcare.common.security.UsuarioActual;
import com.vetcare.common.security.UsuarioToken;
import com.vetcare.historia.client.ServiciosRemotosHistoriaClient;
import com.vetcare.historia.client.ServiciosRemotosHistoriaClient.InfoCita;
import com.vetcare.historia.client.ServiciosRemotosHistoriaClient.InfoMascota;
import com.vetcare.historia.dto.AbrirConsultaRequest;
import com.vetcare.historia.dto.ActualizarConsultaRequest;
import com.vetcare.historia.dto.AlertaVacunaResponse;
import com.vetcare.historia.dto.AltaHospitalariaRequest;
import com.vetcare.historia.dto.AplicarVacunaRequest;
import com.vetcare.historia.dto.DespachoFormulaRequest;
import com.vetcare.historia.dto.DespachoFormulaRequest.ItemDespachado;
import com.vetcare.historia.dto.DocumentosPortalResponse;
import com.vetcare.historia.dto.EmitirFormulaRequest;
import com.vetcare.historia.dto.EsquemaVacunacionRequest;
import com.vetcare.historia.dto.EsquemaVacunacionResponse;
import com.vetcare.historia.dto.EvolucionHospitalizacionRequest;
import com.vetcare.historia.dto.HistoriaClinicaResponse;
import com.vetcare.historia.dto.HospitalizarRequest;
import com.vetcare.historia.dto.ItemPendienteFacturarHistoria;
import com.vetcare.historia.dto.MarcarItemFacturadoRequest;
import com.vetcare.historia.dto.OrdenLaboratorioRequest;
import com.vetcare.historia.dto.ResultadoLaboratorioRequest;
import com.vetcare.historia.dto.ResumenHistoriaResponse;
import com.vetcare.historia.dto.SignosVitalesRequest;
import com.vetcare.historia.dto.VigenciaFormulaResponse;
import com.vetcare.historia.model.AdjuntoClinico;
import com.vetcare.historia.model.ConsultaMedica;
import com.vetcare.historia.model.EsquemaVacunacion;
import com.vetcare.historia.model.EstadoConsulta;
import com.vetcare.historia.model.EstadoFormula;
import com.vetcare.historia.model.EstadoHospitalizacion;
import com.vetcare.historia.model.EstadoOrdenLaboratorio;
import com.vetcare.historia.model.EvolucionHospitalizacion;
import com.vetcare.historia.model.FormulaMedica;
import com.vetcare.historia.model.HistoriaClinica;
import com.vetcare.historia.model.Hospitalizacion;
import com.vetcare.historia.model.ItemFormula;
import com.vetcare.historia.model.NotaAclaratoria;
import com.vetcare.historia.model.OrdenLaboratorio;
import com.vetcare.historia.model.PrioridadOrden;
import com.vetcare.historia.model.SignosVitales;
import com.vetcare.historia.model.VacunaAplicada;
import com.vetcare.historia.repository.EsquemaVacunacionRepository;
import com.vetcare.historia.repository.HistoriaClinicaRepository;

/**
 * Servicio central de historia clínica, consultas, vacunación (RN-01), laboratorio, fórmulas (RN-02) y
 * hospitalización (HU-031 a HU-050).
 */
@Service
public class HistoriaClinicaService {

	public static final List<String> CUBICULOS = List.of("C-01", "C-02", "C-03", "C-04", "C-05", "C-06");
	private static final long MAX_ADJUNTO_BYTES = 5L * 1024 * 1024;

	private final HistoriaClinicaRepository historiaRepository;
	private final EsquemaVacunacionRepository esquemaRepository;
	private final ServiciosRemotosHistoriaClient remotosClient;
	private final AuditoriaService auditoriaService;

	public HistoriaClinicaService(
			HistoriaClinicaRepository historiaRepository,
			EsquemaVacunacionRepository esquemaRepository,
			ServiciosRemotosHistoriaClient remotosClient,
			AuditoriaService auditoriaService) {
		this.historiaRepository = historiaRepository;
		this.esquemaRepository = esquemaRepository;
		this.remotosClient = remotosClient;
		this.auditoriaService = auditoriaService;
	}

	/**
	 * HU-034: Consultar la historia clínica completa de una mascota en orden cronológico (más reciente primero).
	 */
	public HistoriaClinicaResponse obtenerHistoria(String mascotaId) {
		HistoriaClinica historia = obtenerOCrearHistoria(mascotaId);
		validarAccesoPropietario(historia);
		return HistoriaClinicaResponse.de(historia);
	}

	/**
	 * HU-031: Abrir una consulta a partir de una cita en espera; la cita pasa a EN_ATENCION.
	 */
	public ConsultaMedica abrirConsulta(AbrirConsultaRequest req) {
		InfoCita cita = remotosClient.obtenerCita(req.citaId());
		if (!"EN_ESPERA".equalsIgnoreCase(cita.estado())) {
			throw new ConflictoException("Solo se puede abrir consulta desde una cita en estado EN_ESPERA (estado actual: "
					+ cita.estado() + ")");
		}

		HistoriaClinica historia = obtenerOCrearHistoria(cita.mascotaId());
		for (ConsultaMedica existente : historia.getConsultas()) {
			if (cita.id().equals(existente.getCitaId())) {
				return existente;
			}
		}

		UsuarioToken actual = UsuarioActual.buscar().orElse(null);
		String vetId = cita.veterinarioId() != null ? cita.veterinarioId()
				: (actual != null ? actual.id() : "V-01");
		String vetNombre = cita.veterinarioNombre() != null ? cita.veterinarioNombre()
				: (actual != null && actual.nombre() != null ? actual.nombre() : "Veterinario");

		ConsultaMedica consulta = ConsultaMedica.builder()
				.id("CONS-" + generarCodigoCorto())
				.citaId(cita.id())
				.mascotaId(historia.getMascotaId())
				.mascotaNombre(historia.getMascotaNombre())
				.veterinarioId(vetId)
				.veterinarioNombre(vetNombre)
				.fecha(LocalDateTime.now())
				.anamnesis(cita.motivo())
				.estado(EstadoConsulta.ABIERTA)
				.facturado(false)
				.build();

		historia.getConsultas().add(consulta);
		historiaRepository.save(historia);
		remotosClient.cambiarEstadoCita(cita.id(), "EN_ATENCION");
		auditoriaService.registrar("ABRIR_CONSULTA", consulta.getId(),
				"Consulta abierta desde cita " + cita.id() + " para " + historia.getMascotaNombre());
		return consulta;
	}

	/**
	 * HU-032: Registrar los signos vitales con validación de rangos fisiológicos.
	 */
	public ConsultaMedica registrarSignosVitales(String consultaId, SignosVitalesRequest req) {
		if (req.pesoKg() == null || req.pesoKg() <= 0 || req.pesoKg() > 250) {
			throw new ValidacionException("Valor fuera de rango: peso inválido");
		}
		if (req.temperatura() == null || req.temperatura() < 30.0 || req.temperatura() > 45.0) {
			throw new ValidacionException("Valor fuera de rango: temperatura inválida");
		}
		if (req.frecuenciaCardiaca() != null && (req.frecuenciaCardiaca() < 20 || req.frecuenciaCardiaca() > 350)) {
			throw new ValidacionException("Valor fuera de rango: frecuencia cardiaca inválida");
		}
		if (req.frecuenciaRespiratoria() != null
				&& (req.frecuenciaRespiratoria() < 5 || req.frecuenciaRespiratoria() > 150)) {
			throw new ValidacionException("Valor fuera de rango: frecuencia respiratoria inválida");
		}

		HistoriaClinica historia = buscarHistoriaPorConsulta(consultaId);
		ConsultaMedica consulta = encontrarConsulta(historia, consultaId);
		if (consulta.getEstado() == EstadoConsulta.CERRADA) {
			throw new ConflictoException("La consulta está cerrada y no admite cambios en signos vitales");
		}

		consulta.setSignosVitales(SignosVitales.builder()
				.pesoKg(req.pesoKg())
				.temperatura(req.temperatura())
				.frecuenciaCardiaca(req.frecuenciaCardiaca())
				.frecuenciaRespiratoria(req.frecuenciaRespiratoria())
				.responsable(UsuarioActual.responsable())
				.fechaRegistro(LocalDateTime.now())
				.build());
		historiaRepository.save(historia);
		return consulta;
	}

	/**
	 * HU-033 / HU-035: Registrar anamnesis, examen físico, diagnóstico y plan (o nota aclaratoria si está cerrada).
	 */
	public ConsultaMedica actualizarConsulta(String consultaId, ActualizarConsultaRequest req) {
		HistoriaClinica historia = buscarHistoriaPorConsulta(consultaId);
		ConsultaMedica consulta = encontrarConsulta(historia, consultaId);

		if (consulta.getEstado() == EstadoConsulta.CERRADA) {
			if (req.notaAclaratoria() != null && !req.notaAclaratoria().isBlank()) {
				if (consulta.getNotasAclaratorias() == null) {
					consulta.setNotasAclaratorias(new ArrayList<>());
				}
				consulta.getNotasAclaratorias().add(NotaAclaratoria.builder()
						.fecha(LocalDateTime.now())
						.autor(UsuarioActual.responsable())
						.texto(req.notaAclaratoria().trim())
						.build());
				historiaRepository.save(historia);
				return consulta;
			}
			throw new ConflictoException("Una consulta cerrada no se edita; solo admite notas aclaratorias");
		}

		if (req.anamnesis() != null) {
			consulta.setAnamnesis(req.anamnesis().trim());
		}
		if (req.examenFisico() != null) {
			consulta.setExamenFisico(req.examenFisico().trim());
		}
		if (req.diagnostico() != null) {
			consulta.setDiagnostico(req.diagnostico().trim());
		}
		if (req.plan() != null) {
			consulta.setPlan(req.plan().trim());
		}
		if (req.notaAclaratoria() != null && !req.notaAclaratoria().isBlank()) {
			consulta.getNotasAclaratorias().add(NotaAclaratoria.builder()
					.fecha(LocalDateTime.now())
					.autor(UsuarioActual.responsable())
					.texto(req.notaAclaratoria().trim())
					.build());
		}
		historiaRepository.save(historia);
		return consulta;
	}

	/**
	 * HU-035: Cerrar la consulta (diagnóstico obligatorio; la cita pasa a ATENDIDA).
	 */
	public ConsultaMedica cerrarConsulta(String consultaId) {
		HistoriaClinica historia = buscarHistoriaPorConsulta(consultaId);
		ConsultaMedica consulta = encontrarConsulta(historia, consultaId);
		if (consulta.getEstado() == EstadoConsulta.CERRADA) {
			throw new ConflictoException("La consulta ya se encuentra cerrada");
		}
		if (consulta.getDiagnostico() == null || consulta.getDiagnostico().isBlank()) {
			throw new ValidacionException("Diagnóstico obligatorio");
		}
		consulta.setEstado(EstadoConsulta.CERRADA);
		consulta.setFacturado(false);
		historiaRepository.save(historia);
		if (consulta.getCitaId() != null) {
			remotosClient.cambiarEstadoCita(consulta.getCitaId(), "ATENDIDA");
		}
		auditoriaService.registrar("CERRAR_CONSULTA", consulta.getId(),
				"Consulta cerrada con diagnóstico: " + consulta.getDiagnostico());
		return consulta;
	}

	public ConsultaMedica obtenerConsulta(String consultaId) {
		HistoriaClinica historia = buscarHistoriaPorConsulta(consultaId);
		return encontrarConsulta(historia, consultaId);
	}

	public List<ConsultaMedica> listarConsultas(EstadoConsulta estado, String veterinarioId) {
		return historiaRepository.findAll().stream()
				.flatMap(h -> h.getConsultas().stream())
				.filter(c -> estado == null || c.getEstado() == estado)
				.filter(c -> veterinarioId == null || veterinarioId.isBlank()
						|| veterinarioId.equals(c.getVeterinarioId()))
				.sorted(Comparator.comparing(ConsultaMedica::getFecha,
						Comparator.nullsLast(Comparator.reverseOrder())))
				.toList();
	}

	/**
	 * HU-041: Crear orden de laboratorio desde la consulta.
	 */
	public OrdenLaboratorio crearOrdenLaboratorio(String consultaId, OrdenLaboratorioRequest req) {
		HistoriaClinica historia = buscarHistoriaPorConsulta(consultaId);
		ConsultaMedica consulta = encontrarConsulta(historia, consultaId);
		if (consulta.getEstado() == EstadoConsulta.CERRADA) {
			throw new ConflictoException("No se pueden crear órdenes en una consulta cerrada");
		}

		OrdenLaboratorio orden = OrdenLaboratorio.builder()
				.id("LAB-" + generarCodigoCorto())
				.consultaId(consulta.getId())
				.mascotaId(historia.getMascotaId())
				.mascotaNombre(historia.getMascotaNombre())
				.examen(req.examen().trim())
				.prioridad(req.prioridad() != null ? req.prioridad() : PrioridadOrden.NORMAL)
				.estado(EstadoOrdenLaboratorio.PENDIENTE)
				.fechaSolicitud(LocalDateTime.now())
				.publicado(true)
				.facturado(false)
				.build();

		consulta.getOrdenesLaboratorio().add(orden);
		historiaRepository.save(historia);
		auditoriaService.registrar("CREAR_ORDEN_LAB", orden.getId(),
				"Examen " + orden.getExamen() + " (" + orden.getPrioridad() + ")");
		return orden;
	}

	/**
	 * HU-042: Consultar las órdenes pendientes (urgentes primero y luego por fecha de solicitud).
	 */
	public List<OrdenLaboratorio> listarOrdenesLaboratorio(EstadoOrdenLaboratorio estado) {
		return historiaRepository.findAll().stream()
				.flatMap(h -> h.getConsultas().stream())
				.flatMap(c -> c.getOrdenesLaboratorio().stream())
				.filter(o -> estado == null || o.getEstado() == estado)
				.sorted(Comparator
						.comparing((OrdenLaboratorio o) -> o.getPrioridad() == PrioridadOrden.URGENTE ? 0 : 1)
						.thenComparing(OrdenLaboratorio::getFechaSolicitud,
								Comparator.nullsLast(Comparator.naturalOrder())))
				.toList();
	}

	/**
	 * HU-043: Registrar resultados de laboratorio; un resultado completado no se modifica (409).
	 */
	public OrdenLaboratorio registrarResultadoLaboratorio(String ordenId, ResultadoLaboratorioRequest req) {
		HistoriaClinica historia = historiaRepository.buscarPorOrdenLaboratorioId(ordenId)
				.orElseThrow(() -> new RecursoNoEncontradoException("Orden de laboratorio no encontrada"));

		OrdenLaboratorio orden = historia.getConsultas().stream()
				.flatMap(c -> c.getOrdenesLaboratorio().stream())
				.filter(o -> ordenId.equals(o.getId()))
				.findFirst()
				.orElseThrow(() -> new RecursoNoEncontradoException("Orden de laboratorio no encontrada"));

		if (orden.getEstado() == EstadoOrdenLaboratorio.COMPLETADA) {
			throw new ConflictoException("La orden de laboratorio ya está completada y su resultado no se puede modificar");
		}

		orden.setResultado(req.resultado().trim());
		orden.setEstado(EstadoOrdenLaboratorio.COMPLETADA);
		orden.setFechaResultado(LocalDateTime.now());
		orden.setResponsable(UsuarioActual.responsable());
		if (req.publicado() != null) {
			orden.setPublicado(req.publicado());
		}
		orden.setFacturado(false);
		historiaRepository.save(historia);
		auditoriaService.registrar("RESULTADO_LABORATORIO", orden.getId(),
				"Resultado registrado para " + orden.getExamen());
		return orden;
	}

	/**
	 * HU-044: Ver resultados de laboratorio de una mascota.
	 */
	public List<OrdenLaboratorio> listarLaboratorioPorMascota(String mascotaId) {
		HistoriaClinica historia = obtenerOCrearHistoria(mascotaId);
		return historia.getConsultas().stream()
				.flatMap(c -> c.getOrdenesLaboratorio().stream())
				.sorted(Comparator.comparing(OrdenLaboratorio::getFechaSolicitud,
						Comparator.nullsLast(Comparator.reverseOrder())))
				.toList();
	}

	/**
	 * HU-045 / RN-02: Emitir fórmula médica con vigencia de 30 días por defecto y alerta de alergias.
	 */
	public FormulaMedica emitirFormula(String consultaId, EmitirFormulaRequest req) {
		HistoriaClinica historia = buscarHistoriaPorConsulta(consultaId);
		ConsultaMedica consulta = encontrarConsulta(historia, consultaId);
		if (consulta.getEstado() == EstadoConsulta.CERRADA) {
			throw new ConflictoException("No se puede emitir una fórmula en una consulta cerrada");
		}

		sincronizarAlertasMascota(historia);
		List<String> alergiasMascota = historia.getAlergias() != null ? historia.getAlergias() : List.of();
		String conflictoAlergia = detectarConflictoAlergia(alergiasMascota, req.items());
		if (conflictoAlergia != null && !Boolean.TRUE.equals(req.confirmarAlergia())) {
			throw new ReglaNegocioException("La mascota registra alergia a " + conflictoAlergia
					+ ". Confirme con confirmarAlergia=true para emitir la fórmula bajo criterio médico.");
		}

		LocalDate hoy = LocalDate.now();
		int diasVigencia = req.vigenciaDias() != null && req.vigenciaDias() > 0 ? req.vigenciaDias() : 30;
		List<ItemFormula> items = req.items().stream()
				.map(i -> ItemFormula.builder()
						.medicamentoId(i.medicamentoId().trim())
						.nombre(i.nombre().trim())
						.dosis(i.dosis().trim())
						.frecuencia(i.frecuencia().trim())
						.duracionDias(i.duracionDias())
						.cantidad(i.cantidad())
						.cantidadDespachada(0)
						.build())
				.collect(Collectors.toCollection(ArrayList::new));

		FormulaMedica formula = FormulaMedica.builder()
				.id("FORM-" + generarCodigoCorto())
				.consultaId(consulta.getId())
				.mascotaId(historia.getMascotaId())
				.mascotaNombre(historia.getMascotaNombre())
				.veterinarioId(consulta.getVeterinarioId())
				.veterinarioNombre(consulta.getVeterinarioNombre())
				.items(items)
				.fechaEmision(hoy)
				.vigenteHasta(hoy.plusDays(diasVigencia))
				.estado(EstadoFormula.VIGENTE)
				.observaciones(req.observaciones())
				.publicado(req.publicado() == null || req.publicado())
				.build();

		consulta.getFormulas().add(formula);
		historiaRepository.save(historia);
		auditoriaService.registrar("EMITIR_FORMULA", formula.getId(),
				"Fórmula emitida para " + historia.getMascotaNombre() + " vigente hasta " + formula.getVigenteHasta());
		return formula;
	}

	/**
	 * HU-046 / RN-02: Consultar si una fórmula está vigente y sus cantidades pendientes.
	 */
	public VigenciaFormulaResponse consultarVigenciaFormula(String formulaId) {
		HistoriaClinica historia = historiaRepository.buscarPorFormulaId(formulaId)
				.orElseThrow(() -> new RecursoNoEncontradoException("Fórmula médica no encontrada"));
		FormulaMedica formula = encontrarFormula(historia, formulaId);
		return evaluarVigencia(formula);
	}

	public List<VigenciaFormulaResponse> listarFormulas() {
		return historiaRepository.findAll().stream()
				.flatMap(h -> h.getConsultas().stream())
				.flatMap(c -> c.getFormulas().stream())
				.sorted(Comparator.comparing(FormulaMedica::getFechaEmision,
						Comparator.nullsLast(Comparator.reverseOrder())))
				.map(this::evaluarVigencia)
				.toList();
	}

	/**
	 * RN-02: Descontar las cantidades despachadas en farmacia.
	 */
	public VigenciaFormulaResponse registrarDespachoFormula(String formulaId, DespachoFormulaRequest req) {
		HistoriaClinica historia = historiaRepository.buscarPorFormulaId(formulaId)
				.orElseThrow(() -> new RecursoNoEncontradoException("Fórmula médica no encontrada"));
		FormulaMedica formula = encontrarFormula(historia, formulaId);
		VigenciaFormulaResponse vigencia = evaluarVigencia(formula);
		if (!vigencia.vigente()) {
			throw new ReglaNegocioException("No se puede despachar sin fórmula vigente (" + vigencia.motivoNoVigente() + ")");
		}

		for (ItemDespachado despachado : req.items()) {
			ItemFormula item = formula.getItems().stream()
					.filter(i -> i.getMedicamentoId().equalsIgnoreCase(despachado.medicamentoId()))
					.findFirst()
					.orElseThrow(() -> new ReglaNegocioException(
							"El medicamento " + despachado.medicamentoId() + " no está incluido en la fórmula"));
			if (despachado.cantidad() > item.cantidadPendiente()) {
				throw new ReglaNegocioException("La cantidad solicitada (" + despachado.cantidad()
						+ ") supera la cantidad pendiente en la fórmula (" + item.cantidadPendiente() + ")");
			}
		}

		for (ItemDespachado despachado : req.items()) {
			ItemFormula item = formula.getItems().stream()
					.filter(i -> i.getMedicamentoId().equalsIgnoreCase(despachado.medicamentoId()))
					.findFirst()
					.orElseThrow();
			item.setCantidadDespachada(item.getCantidadDespachada() + despachado.cantidad());
		}

		boolean todoDespachado = formula.getItems().stream().allMatch(i -> i.cantidadPendiente() == 0);
		if (todoDespachado) {
			formula.setEstado(EstadoFormula.DESPACHADA);
		}

		historiaRepository.save(historia);
		auditoriaService.registrar("DESPACHO_FORMULA", formula.getId(),
				"Actualización de cantidades despachadas en fórmula " + formula.getId());
		return evaluarVigencia(formula);
	}

	/**
	 * HU-036 / RN-01: Definir esquema de vacunación por especie.
	 */
	public EsquemaVacunacionResponse definirEsquemaVacunacion(EsquemaVacunacionRequest req) {
		String especie = req.especie().trim();
		String vacuna = req.vacuna().trim();
		EsquemaVacunacion esquema = esquemaRepository
				.findByEspecieIgnoreCaseAndVacunaIgnoreCase(especie, vacuna)
				.orElseGet(EsquemaVacunacion::new);
		esquema.setEspecie(especie);
		esquema.setVacuna(vacuna);
		esquema.setNumeroDosis(req.numeroDosis());
		esquema.setIntervaloDias(req.intervaloDias());
		EsquemaVacunacion guardado = esquemaRepository.save(esquema);
		auditoriaService.registrar("ESQUEMA_VACUNACION", guardado.getId(),
				guardado.getEspecie() + " - " + guardado.getVacuna() + " (" + guardado.getNumeroDosis() + " dosis cada "
						+ guardado.getIntervaloDias() + " días)");
		return EsquemaVacunacionResponse.de(guardado);
	}

	public List<EsquemaVacunacionResponse> listarEsquemasVacunacion(String especie) {
		List<EsquemaVacunacion> lista = (especie != null && !especie.isBlank())
				? esquemaRepository.findByEspecieIgnoreCase(especie.trim())
				: esquemaRepository.findAll();
		return lista.stream().map(EsquemaVacunacionResponse::de).toList();
	}

	/**
	 * HU-037 / RN-01: Registrar vacuna aplicada y calcular próxima dosis según el esquema de la especie.
	 */
	public VacunaAplicada registrarVacuna(String mascotaId, AplicarVacunaRequest req) {
		HistoriaClinica historia = obtenerOCrearHistoria(mascotaId);
		String especie = historia.getEspecie() != null ? historia.getEspecie() : "Canino";

		EsquemaVacunacion esquema = esquemaRepository
				.findByEspecieIgnoreCaseAndVacunaIgnoreCase(especie, req.vacuna().trim())
				.orElseThrow(() -> new ValidacionException(
						"La vacuna '" + req.vacuna() + "' no pertenece al esquema de vacunación de la especie "
								+ especie));

		if (req.dosis() > esquema.getNumeroDosis()) {
			throw new ValidacionException("La dosis " + req.dosis() + " supera el máximo de "
					+ esquema.getNumeroDosis() + " dosis del esquema de " + esquema.getVacuna());
		}

		LocalDate fechaAplicacion = req.fechaAplicacion() != null ? req.fechaAplicacion() : LocalDate.now();
		LocalDate proximaDosis = fechaAplicacion.plusDays(esquema.getIntervaloDias());

		UsuarioToken actual = UsuarioActual.buscar().orElse(null);
		VacunaAplicada vacuna = VacunaAplicada.builder()
				.id("VAC-" + generarCodigoCorto())
				.vacuna(esquema.getVacuna())
				.dosis(req.dosis())
				.lote(req.lote().trim())
				.fechaAplicacion(fechaAplicacion)
				.proximaDosis(proximaDosis)
				.veterinarioId(actual != null ? actual.id() : "V-01")
				.veterinarioNombre(actual != null && actual.nombre() != null ? actual.nombre() : "Veterinario")
				.build();

		historia.getVacunas().add(vacuna);
		historiaRepository.save(historia);
		auditoriaService.registrar("APLICAR_VACUNA", vacuna.getId(),
				vacuna.getVacuna() + " dosis " + vacuna.getDosis() + " a " + historia.getMascotaNombre()
						+ " (próxima: " + vacuna.getProximaDosis() + ")");
		return vacuna;
	}

	/**
	 * HU-038 / RN-01: Alertas de vacunas próximas a vencer (en los próximos N días) o ya vencidas.
	 */
	public List<AlertaVacunaResponse> consultarAlertasVacunas(int dias) {
		LocalDate hoy = LocalDate.now();
		LocalDate limite = hoy.plusDays(Math.max(0, dias));
		List<AlertaVacunaResponse> alertas = new ArrayList<>();

		for (HistoriaClinica h : historiaRepository.findAll()) {
			if (h.getVacunas() == null) {
				continue;
			}
			for (VacunaAplicada v : h.getVacunas()) {
				if (v.getProximaDosis() != null && !v.getProximaDosis().isAfter(limite)) {
					long diasRestantes = ChronoUnit.DAYS.between(hoy, v.getProximaDosis());
					String estadoAlerta = v.getProximaDosis().isBefore(hoy) ? "VENCIDA" : "PROXIMA";
					alertas.add(new AlertaVacunaResponse(
							h.getMascotaId(),
							h.getMascotaNombre(),
							h.getMascotaCodigo(),
							h.getPropietarioId(),
							h.getPropietarioNombre(),
							h.getPropietarioTelefono(),
							v.getVacuna(),
							v.getDosis(),
							v.getFechaAplicacion(),
							v.getProximaDosis(),
							diasRestantes,
							estadoAlerta));
				}
			}
		}
		alertas.sort(Comparator.comparing(AlertaVacunaResponse::proximaDosis));
		return alertas;
	}

	/**
	 * HU-047: Ordenar hospitalización de una mascota con motivo y cubículo (6 cubículos: C-01 a C-06).
	 */
	public Hospitalizacion hospitalizar(HospitalizarRequest req) {
		HistoriaClinica historia = obtenerOCrearHistoria(req.mascotaId());
		boolean yaHospitalizada = historia.getHospitalizaciones().stream()
				.anyMatch(h -> h.getEstado() == EstadoHospitalizacion.ACTIVA);
		if (yaHospitalizada) {
			throw new ConflictoException("La mascota ya tiene una hospitalización activa");
		}

		Set<String> ocupados = obtenerCubiculosOcupados();
		if (ocupados.size() >= CUBICULOS.size()) {
			throw new ConflictoException("Sin cubículos disponibles");
		}

		String cubiculoElegido = req.cubiculo() != null && !req.cubiculo().isBlank()
				? req.cubiculo().trim().toUpperCase()
				: CUBICULOS.stream().filter(c -> !ocupados.contains(c)).findFirst()
						.orElseThrow(() -> new ConflictoException("Sin cubículos disponibles"));

		if (!CUBICULOS.contains(cubiculoElegido)) {
			throw new ValidacionException("Cubículo inválido. Cubículos válidos: " + CUBICULOS);
		}
		if (ocupados.contains(cubiculoElegido)) {
			throw new ConflictoException("Sin cubículos disponibles: el cubículo " + cubiculoElegido + " está ocupado");
		}

		UsuarioToken actual = UsuarioActual.buscar().orElse(null);
		Hospitalizacion hosp = Hospitalizacion.builder()
				.id("HOSP-" + generarCodigoCorto())
				.mascotaId(historia.getMascotaId())
				.mascotaNombre(historia.getMascotaNombre())
				.motivo(req.motivo().trim())
				.cubiculo(cubiculoElegido)
				.veterinarioId(actual != null ? actual.id() : "V-01")
				.veterinarioNombre(actual != null && actual.nombre() != null ? actual.nombre() : "Veterinario")
				.fechaIngreso(LocalDateTime.now())
				.estado(EstadoHospitalizacion.ACTIVA)
				.dias(1)
				.facturado(false)
				.build();

		historia.getHospitalizaciones().add(hosp);
		historiaRepository.save(historia);
		auditoriaService.registrar("HOSPITALIZAR", hosp.getId(),
				historia.getMascotaNombre() + " hospitalizado en cubículo " + cubiculoElegido);
		return hosp;
	}

	/**
	 * HU-048: Registrar evolución y medicamentos administrados durante la hospitalización.
	 */
	public Hospitalizacion registrarEvolucion(String hospitalizacionId, EvolucionHospitalizacionRequest req) {
		HistoriaClinica historia = historiaRepository.buscarPorHospitalizacionId(hospitalizacionId)
				.orElseThrow(() -> new RecursoNoEncontradoException("Hospitalización no encontrada"));
		Hospitalizacion hosp = encontrarHospitalizacion(historia, hospitalizacionId);
		if (hosp.getEstado() != EstadoHospitalizacion.ACTIVA) {
			throw new ConflictoException("Solo se pueden registrar evoluciones en una hospitalización activa");
		}

		hosp.getEvoluciones().add(EvolucionHospitalizacion.builder()
				.id("EVOL-" + generarCodigoCorto())
				.fecha(LocalDateTime.now())
				.temperatura(req.temperatura())
				.signos(req.signos())
				.medicamentosAdministrados(req.medicamentosAdministrados())
				.observaciones(req.observaciones().trim())
				.responsable(UsuarioActual.responsable())
				.build());

		historiaRepository.save(historia);
		return hosp;
	}

	/**
	 * HU-049: Dar de alta hospitalaria: calcula los días de estancia, libera el cubículo y deja pendiente de facturar.
	 */
	public Hospitalizacion darAltaHospitalaria(String hospitalizacionId, AltaHospitalariaRequest req) {
		HistoriaClinica historia = historiaRepository.buscarPorHospitalizacionId(hospitalizacionId)
				.orElseThrow(() -> new RecursoNoEncontradoException("Hospitalización no encontrada"));
		Hospitalizacion hosp = encontrarHospitalizacion(historia, hospitalizacionId);
		if (hosp.getEstado() == EstadoHospitalizacion.ALTA) {
			throw new ConflictoException("La hospitalización ya tiene alta registrada");
		}

		LocalDateTime fechaAlta = (req != null && req.fechaAlta() != null) ? req.fechaAlta() : LocalDateTime.now();
		long diasCalculados = ChronoUnit.DAYS.between(hosp.getFechaIngreso().toLocalDate(), fechaAlta.toLocalDate());
		int diasEstancia = (int) Math.max(1, diasCalculados);

		hosp.setFechaAlta(fechaAlta);
		hosp.setDias(diasEstancia);
		hosp.setEstado(EstadoHospitalizacion.ALTA);
		if (req != null && req.observacionesAlta() != null) {
			hosp.setObservacionesAlta(req.observacionesAlta().trim());
		}
		hosp.setFacturado(false);

		historiaRepository.save(historia);
		auditoriaService.registrar("ALTA_HOSPITALARIA", hosp.getId(),
				"Alta hospitalaria de " + hosp.getMascotaNombre() + " (" + diasEstancia + " días)");
		return hosp;
	}

	public List<Hospitalizacion> listarHospitalizaciones(EstadoHospitalizacion estado) {
		return historiaRepository.findAll().stream()
				.flatMap(h -> h.getHospitalizaciones().stream())
				.filter(hosp -> estado == null || hosp.getEstado() == estado)
				.sorted(Comparator.comparing(Hospitalizacion::getFechaIngreso,
						Comparator.nullsLast(Comparator.reverseOrder())))
				.toList();
	}

	/**
	 * HU-040: Adjuntar archivo (PDF, JPG o PNG de máximo 5 MB) a la historia clínica.
	 */
	public AdjuntoClinico adjuntarArchivo(String mascotaId, String consultaId, String descripcion,
			MultipartFile archivo) {
		if (archivo == null || archivo.isEmpty()) {
			throw new ValidacionException("Debe seleccionar un archivo");
		}
		if (archivo.getSize() > MAX_ADJUNTO_BYTES) {
			throw new VetcareException(org.springframework.http.HttpStatus.CONTENT_TOO_LARGE,
					"El archivo supera el tamaño máximo de 5 MB");
		}
		String contentType = archivo.getContentType() != null ? archivo.getContentType().toLowerCase() : "";
		String nombre = archivo.getOriginalFilename() != null ? archivo.getOriginalFilename() : "adjunto";
		String nombreLower = nombre.toLowerCase();
		boolean tipoPermitido = contentType.contains("pdf") || contentType.contains("jpeg")
				|| contentType.contains("jpg") || contentType.contains("png")
				|| nombreLower.endsWith(".pdf") || nombreLower.endsWith(".jpg")
				|| nombreLower.endsWith(".jpeg") || nombreLower.endsWith(".png");
		if (!tipoPermitido) {
			throw new ValidacionException("Solo se permiten archivos PDF, JPG o PNG");
		}

		try {
			HistoriaClinica historia = obtenerOCrearHistoria(mascotaId);
			AdjuntoClinico adjunto = AdjuntoClinico.builder()
					.id("ADJ-" + generarCodigoCorto())
					.consultaId(consultaId)
					.nombreArchivo(nombre)
					.tipoContenido(contentType)
					.tamanoBytes(archivo.getSize())
					.descripcion(descripcion)
					.fechaSubida(LocalDateTime.now())
					.autor(UsuarioActual.responsable())
					.datosBase64(Base64.getEncoder().encodeToString(archivo.getBytes()))
					.build();
			historia.getAdjuntos().add(adjunto);
			historiaRepository.save(historia);
			return adjunto;
		} catch (java.io.IOException e) {
			throw new ValidacionException("No se pudo leer el archivo adjunto");
		}
	}

	/**
	 * HU-039: Carné de vacunación de una mascota para el portal del propietario.
	 */
	public List<VacunaAplicada> obtenerVacunasPortal(String mascotaId) {
		HistoriaClinica historia = obtenerOCrearHistoria(mascotaId);
		validarAccesoPropietario(historia);
		return historia.getVacunas();
	}

	/**
	 * HU-050: Resultados de laboratorio y fórmulas publicados de una mascota para el portal del propietario.
	 */
	public DocumentosPortalResponse obtenerDocumentosPortal(String mascotaId) {
		HistoriaClinica historia = obtenerOCrearHistoria(mascotaId);
		validarAccesoPropietario(historia);
		List<FormulaMedica> formulas = historia.getConsultas().stream()
				.flatMap(c -> c.getFormulas().stream())
				.filter(FormulaMedica::isPublicado)
				.toList();
		List<OrdenLaboratorio> resultados = historia.getConsultas().stream()
				.flatMap(c -> c.getOrdenesLaboratorio().stream())
				.filter(o -> o.getEstado() == EstadoOrdenLaboratorio.COMPLETADA && o.isPublicado())
				.toList();
		return new DocumentosPortalResponse(historia.getMascotaId(), historia.getMascotaNombre(), formulas, resultados);
	}

	/**
	 * Ítems pendientes de facturar de una mascota: consultas cerradas, exámenes completados y hospitalizaciones con alta.
	 */
	public List<ItemPendienteFacturarHistoria> listarPendientesFacturar(String mascotaId) {
		HistoriaClinica historia = obtenerOCrearHistoria(mascotaId);
		List<ItemPendienteFacturarHistoria> items = new ArrayList<>();

		for (ConsultaMedica c : historia.getConsultas()) {
			if (c.getEstado() == EstadoConsulta.CERRADA && !c.isFacturado()) {
				items.add(new ItemPendienteFacturarHistoria(
						c.getId(),
						historia.getMascotaId(),
						"CONSULTA",
						"Consulta médica - " + (c.getDiagnostico() != null ? c.getDiagnostico() : "General"),
						1,
						c.getFecha(),
						false));
			}
			for (OrdenLaboratorio o : c.getOrdenesLaboratorio()) {
				if (o.getEstado() == EstadoOrdenLaboratorio.COMPLETADA && !o.isFacturado()) {
					items.add(new ItemPendienteFacturarHistoria(
							o.getId(),
							historia.getMascotaId(),
							"EXAMEN",
							"Examen de laboratorio: " + o.getExamen(),
							1,
							o.getFechaResultado(),
							false));
				}
			}
		}

		for (Hospitalizacion h : historia.getHospitalizaciones()) {
			if (h.getEstado() == EstadoHospitalizacion.ALTA && !h.isFacturado()) {
				items.add(new ItemPendienteFacturarHistoria(
						h.getId(),
						historia.getMascotaId(),
						"HOSPITALIZACION_DIA",
						"Estancia hospitalaria en cubículo " + h.getCubiculo() + " (" + h.getMotivo() + ")",
						Math.max(1, h.getDias()),
						h.getFechaAlta(),
						false));
			}
		}
		return items;
	}

	/**
	 * Marca o desmarca (en caso de anulación de factura) un ítem clínico como facturado.
	 */
	public void marcarItemFacturado(String itemId, MarcarItemFacturadoRequest req) {
		boolean valor = req != null ? req.valorEfectivo() : true;

		var porConsulta = historiaRepository.buscarPorConsultaId(itemId);
		if (porConsulta.isPresent()) {
			HistoriaClinica h = porConsulta.get();
			encontrarConsulta(h, itemId).setFacturado(valor);
			historiaRepository.save(h);
			return;
		}

		var porOrden = historiaRepository.buscarPorOrdenLaboratorioId(itemId);
		if (porOrden.isPresent()) {
			HistoriaClinica h = porOrden.get();
			h.getConsultas().stream()
					.flatMap(c -> c.getOrdenesLaboratorio().stream())
					.filter(o -> itemId.equals(o.getId()))
					.findFirst()
					.ifPresent(o -> o.setFacturado(valor));
			historiaRepository.save(h);
			return;
		}

		var porHosp = historiaRepository.buscarPorHospitalizacionId(itemId);
		if (porHosp.isPresent()) {
			HistoriaClinica h = porHosp.get();
			encontrarHospitalizacion(h, itemId).setFacturado(valor);
			historiaRepository.save(h);
			return;
		}

		throw new RecursoNoEncontradoException("Ítem clínico no encontrado: " + itemId);
	}

	/**
	 * HU-072: Resumen clínico para el tablero del administrador.
	 */
	public ResumenHistoriaResponse obtenerResumen(LocalDate desde, LocalDate hasta) {
		LocalDate inicio = desde != null ? desde : LocalDate.now().minusDays(7);
		LocalDate fin = hasta != null ? hasta : LocalDate.now();

		List<HistoriaClinica> historias = historiaRepository.findAll();
		List<ConsultaMedica> todasConsultas = historias.stream()
				.flatMap(h -> h.getConsultas().stream())
				.toList();

		long enPeriodo = todasConsultas.stream()
				.filter(c -> c.getFecha() != null
						&& !c.getFecha().toLocalDate().isBefore(inicio)
						&& !c.getFecha().toLocalDate().isAfter(fin))
				.count();
		long abiertas = todasConsultas.stream().filter(c -> c.getEstado() == EstadoConsulta.ABIERTA).count();
		long cerradas = todasConsultas.stream().filter(c -> c.getEstado() == EstadoConsulta.CERRADA).count();

		Set<String> ocupados = obtenerCubiculosOcupados();
		List<String> libres = CUBICULOS.stream().filter(c -> !ocupados.contains(c)).toList();

		long ordenesPendientes = historias.stream()
				.flatMap(h -> h.getConsultas().stream())
				.flatMap(c -> c.getOrdenesLaboratorio().stream())
				.filter(o -> o.getEstado() == EstadoOrdenLaboratorio.PENDIENTE)
				.count();

		return new ResumenHistoriaResponse(
				inicio,
				fin,
				enPeriodo,
				abiertas,
				cerradas,
				ocupados.size(),
				ordenesPendientes,
				libres,
				ocupados.stream().sorted().toList());
	}

	public VigenciaFormulaResponse evaluarVigencia(FormulaMedica formula) {
		LocalDate hoy = LocalDate.now();
		if (formula.getEstado() == EstadoFormula.ANULADA) {
			return new VigenciaFormulaResponse(formula.getId(), formula.getConsultaId(), formula.getMascotaId(),
					formula.getMascotaNombre(), false, EstadoFormula.ANULADA, "No vigente: Anulada",
					formula.getFechaEmision(), formula.getVigenteHasta(), formula.getItems());
		}
		if (formula.getEstado() == EstadoFormula.VENCIDA
				|| (formula.getVigenteHasta() != null && hoy.isAfter(formula.getVigenteHasta()))) {
			return new VigenciaFormulaResponse(formula.getId(), formula.getConsultaId(), formula.getMascotaId(),
					formula.getMascotaNombre(), false, EstadoFormula.VENCIDA, "No vigente: Vencida",
					formula.getFechaEmision(), formula.getVigenteHasta(), formula.getItems());
		}
		boolean sinPendientes = formula.getEstado() == EstadoFormula.DESPACHADA
				|| formula.getItems() == null
				|| formula.getItems().isEmpty()
				|| formula.getItems().stream().allMatch(i -> i.cantidadPendiente() <= 0);
		if (sinPendientes) {
			return new VigenciaFormulaResponse(formula.getId(), formula.getConsultaId(), formula.getMascotaId(),
					formula.getMascotaNombre(), false, EstadoFormula.DESPACHADA, "No vigente: Ya despachada",
					formula.getFechaEmision(), formula.getVigenteHasta(), formula.getItems());
		}
		return new VigenciaFormulaResponse(formula.getId(), formula.getConsultaId(), formula.getMascotaId(),
				formula.getMascotaNombre(), true, EstadoFormula.VIGENTE, null,
				formula.getFechaEmision(), formula.getVigenteHasta(), formula.getItems());
	}

	static String detectarConflictoAlergia(List<String> alergias,
			List<EmitirFormulaRequest.ItemFormulaRequest> items) {
		if (alergias == null || alergias.isEmpty() || items == null) {
			return null;
		}
		for (String alergia : alergias) {
			if (alergia == null || alergia.isBlank()) {
				continue;
			}
			String aLower = alergia.trim().toLowerCase();
			for (var item : items) {
				String nLower = item.nombre() != null ? item.nombre().toLowerCase() : "";
				if (nLower.contains(aLower) || aLower.contains(nLower)) {
					return alergia;
				}
				if (aLower.contains("penicilina")
						&& (nLower.contains("amoxicilina") || nLower.contains("ampicilina")
								|| nLower.contains("penicilina"))) {
					return alergia + " (familia betalactámicos: " + item.nombre() + ")";
				}
			}
		}
		return null;
	}

	private HistoriaClinica obtenerOCrearHistoria(String mascotaId) {
		return historiaRepository.findByMascotaId(mascotaId).orElseGet(() -> {
			InfoMascota info = remotosClient.obtenerMascota(mascotaId);
			HistoriaClinica nueva = HistoriaClinica.builder()
					.id("HC-" + info.id())
					.mascotaId(info.id())
					.mascotaNombre(info.nombre())
					.mascotaCodigo(info.codigo())
					.especie(info.especie())
					.raza(info.raza())
					.propietarioId(info.propietarioId())
					.propietarioNombre(info.propietarioNombre())
					.propietarioTelefono(info.propietarioTelefono())
					.alergias(new ArrayList<>(info.alergias()))
					.condicionesCronicas(new ArrayList<>(info.condicionesCronicas()))
					.build();
			return historiaRepository.save(nueva);
		});
	}

	private void sincronizarAlertasMascota(HistoriaClinica historia) {
		try {
			InfoMascota info = remotosClient.obtenerMascota(historia.getMascotaId());
			historia.setAlergias(new ArrayList<>(info.alergias()));
			historia.setCondicionesCronicas(new ArrayList<>(info.condicionesCronicas()));
			historia.setPropietarioTelefono(info.propietarioTelefono());
		} catch (RuntimeException ignored) {
			// Si ms-pacientes no responde, se usan las alertas ya almacenadas en la historia.
		}
	}

	private void validarAccesoPropietario(HistoriaClinica historia) {
		UsuarioToken token = UsuarioActual.buscar().orElse(null);
		if (token != null && token.rol() == Rol.PROPIETARIO
				&& (token.propietarioId() == null || !token.propietarioId().equals(historia.getPropietarioId()))) {
			throw new AccesoDenegadoException("Acceso denegado: la mascota no pertenece al propietario autenticado");
		}
	}

	private Set<String> obtenerCubiculosOcupados() {
		return historiaRepository.findAll().stream()
				.flatMap(h -> h.getHospitalizaciones().stream())
				.filter(hosp -> hosp.getEstado() == EstadoHospitalizacion.ACTIVA && hosp.getCubiculo() != null)
				.map(hosp -> hosp.getCubiculo().toUpperCase())
				.collect(Collectors.toSet());
	}

	private HistoriaClinica buscarHistoriaPorConsulta(String consultaId) {
		return historiaRepository.buscarPorConsultaId(consultaId)
				.orElseThrow(() -> new RecursoNoEncontradoException("Consulta no encontrada: " + consultaId));
	}

	private static ConsultaMedica encontrarConsulta(HistoriaClinica historia, String consultaId) {
		return historia.getConsultas().stream()
				.filter(c -> consultaId.equals(c.getId()))
				.findFirst()
				.orElseThrow(() -> new RecursoNoEncontradoException("Consulta no encontrada: " + consultaId));
	}

	private static FormulaMedica encontrarFormula(HistoriaClinica historia, String formulaId) {
		return historia.getConsultas().stream()
				.flatMap(c -> c.getFormulas().stream())
				.filter(f -> formulaId.equals(f.getId()))
				.findFirst()
				.orElseThrow(() -> new RecursoNoEncontradoException("Fórmula no encontrada: " + formulaId));
	}

	private static Hospitalizacion encontrarHospitalizacion(HistoriaClinica historia, String hospitalizacionId) {
		return historia.getHospitalizaciones().stream()
				.filter(h -> hospitalizacionId.equals(h.getId()))
				.findFirst()
				.orElseThrow(() -> new RecursoNoEncontradoException(
						"Hospitalización no encontrada: " + hospitalizacionId));
	}

	private static String generarCodigoCorto() {
		return UUID.randomUUID().toString().substring(0, 8).toUpperCase();
	}
}

