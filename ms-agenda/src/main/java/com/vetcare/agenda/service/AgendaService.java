package com.vetcare.agenda.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.vetcare.agenda.client.PacientesClient;
import com.vetcare.agenda.client.PacientesClient.DatosMascota;
import com.vetcare.agenda.dto.AgendarCitaRequest;
import com.vetcare.agenda.dto.CambiarEstadoCitaRequest;
import com.vetcare.agenda.dto.CitaResponse;
import com.vetcare.agenda.dto.DisponibilidadVeterinarioResponse;
import com.vetcare.agenda.dto.FinalizarPeluqueriaRequest;
import com.vetcare.agenda.dto.HorarioVeterinarioRequest;
import com.vetcare.agenda.dto.HorarioVeterinarioResponse;
import com.vetcare.agenda.dto.MarcarFacturadoRequest;
import com.vetcare.agenda.dto.ReprogramarOCancelarCitaRequest;
import com.vetcare.agenda.dto.ResumenAgendaResponse;
import com.vetcare.agenda.dto.ResumenAgendaResponse.OcupacionVeterinario;
import com.vetcare.agenda.model.Cita;
import com.vetcare.agenda.model.EstadoCita;
import com.vetcare.agenda.model.HorarioVeterinario;
import com.vetcare.agenda.model.TipoCita;
import com.vetcare.agenda.repository.CitaRepository;
import com.vetcare.agenda.repository.HorarioVeterinarioRepository;
import com.vetcare.common.auditoria.AuditoriaService;
import com.vetcare.common.exception.AccesoDenegadoException;
import com.vetcare.common.exception.ConflictoException;
import com.vetcare.common.exception.RecursoNoEncontradoException;
import com.vetcare.common.exception.ReglaNegocioException;
import com.vetcare.common.exception.ValidacionException;
import com.vetcare.common.security.Rol;
import com.vetcare.common.security.UsuarioActual;
import com.vetcare.common.security.UsuarioToken;

/**
 * Lógica de negocio de agenda, citas, cupos (RN-03) y peluquería (HU-021 a HU-029, HU-073).
 */
@Service
public class AgendaService {

	public static final String ID_PELUQUERIA = "PELUQUERIA";

	private final HorarioVeterinarioRepository horarioRepository;
	private final CitaRepository citaRepository;
	private final PacientesClient pacientesClient;
	private final AuditoriaService auditoriaService;

	public AgendaService(HorarioVeterinarioRepository horarioRepository, CitaRepository citaRepository,
			PacientesClient pacientesClient, AuditoriaService auditoriaService) {
		this.horarioRepository = horarioRepository;
		this.citaRepository = citaRepository;
		this.pacientesClient = pacientesClient;
		this.auditoriaService = auditoriaService;
	}

	/**
	 * HU-021: Configurar el horario y el número de cupos diarios de cada veterinario.
	 */
	public HorarioVeterinarioResponse configurarHorario(String veterinarioId, HorarioVeterinarioRequest req) {
		if (req.cuposDiarios() <= 0 || req.duracionCitaMin() <= 0) {
			throw new ValidacionException("El número de cupos y la duración deben ser mayores a cero");
		}
		if (req.horaInicio() == null || req.horaFin() == null || !req.horaFin().isAfter(req.horaInicio())) {
			throw new ValidacionException("La hora final debe ser mayor a la hora inicial");
		}
		if (req.diasSemana() == null || req.diasSemana().isEmpty()) {
			throw new ValidacionException("Debe indicar al menos un día de la semana");
		}

		HorarioVeterinario horario = horarioRepository.findByVeterinarioId(veterinarioId)
				.orElseGet(() -> HorarioVeterinario.builder().veterinarioId(veterinarioId).build());

		String nombre = req.veterinarioNombre() != null && !req.veterinarioNombre().isBlank()
				? req.veterinarioNombre().trim()
				: pacientesClient.obtenerNombreVeterinario(veterinarioId);

		horario.setVeterinarioNombre(nombre);
		horario.setDiasSemana(req.diasSemana());
		horario.setHoraInicio(req.horaInicio());
		horario.setHoraFin(req.horaFin());
		horario.setDuracionCitaMin(req.duracionCitaMin());
		horario.setCuposDiarios(req.cuposDiarios());
		horario.setTipo(req.tipo() != null ? req.tipo()
				: (ID_PELUQUERIA.equalsIgnoreCase(veterinarioId) ? TipoCita.PELUQUERIA : TipoCita.CONSULTA));

		HorarioVeterinario guardado = horarioRepository.save(horario);
		auditoriaService.registrar("CONFIGURAR_HORARIO", guardado.getVeterinarioId(),
				"Cupos diarios: " + guardado.getCuposDiarios() + ", " + guardado.getHoraInicio() + "-"
						+ guardado.getHoraFin());
		return HorarioVeterinarioResponse.de(guardado, generarFranjas(guardado));
	}

	public List<HorarioVeterinarioResponse> listarHorarios() {
		return horarioRepository.findAll().stream()
				.map(h -> HorarioVeterinarioResponse.de(h, generarFranjas(h)))
				.toList();
	}

	/**
	 * HU-023: Consultar la disponibilidad de los veterinarios por fecha.
	 */
	public List<DisponibilidadVeterinarioResponse> consultarDisponibilidad(String veterinarioId, LocalDate fecha) {
		LocalDate fechaConsulta = fecha != null ? fecha : LocalDate.now();
		List<HorarioVeterinario> horarios;
		if (veterinarioId != null && !veterinarioId.isBlank()) {
			HorarioVeterinario h = horarioRepository.findByVeterinarioId(veterinarioId)
					.orElseThrow(() -> new RecursoNoEncontradoException(
							"Horario no configurado para " + veterinarioId));
			horarios = List.of(h);
		} else {
			horarios = horarioRepository.findAll();
		}
		return horarios.stream()
				.map(h -> calcularDisponibilidad(h, fechaConsulta))
				.toList();
	}

	/**
	 * HU-022 / HU-024 / HU-028: Agendar cita médica, desde el portal o de peluquería, aplicando RN-03.
	 */
	public CitaResponse agendarCita(AgendarCitaRequest req, boolean desdePortal) {
		TipoCita tipo = req.tipo() != null ? req.tipo() : TipoCita.CONSULTA;
		String veterinarioId = req.veterinarioId();
		if (tipo == TipoCita.PELUQUERIA && (veterinarioId == null || veterinarioId.isBlank())) {
			veterinarioId = ID_PELUQUERIA;
		}
		if (veterinarioId == null || veterinarioId.isBlank()) {
			throw new ValidacionException("El veterinario es obligatorio");
		}

		DatosMascota mascota = pacientesClient.validarYObtenerMascotaActiva(req.mascotaId());

		if (desdePortal) {
			UsuarioToken token = UsuarioActual.obtener();
			if (token.rol() == Rol.PROPIETARIO
					&& (token.propietarioId() == null || !token.propietarioId().equals(mascota.propietarioId()))) {
				throw new AccesoDenegadoException("No puede solicitar citas para una mascota ajena");
			}
		}

		HorarioVeterinario horario = validarDisponibilidadCupoYFranja(veterinarioId, req.fecha(), req.hora(), null);

		Cita cita = Cita.builder()
				.mascotaId(mascota.id())
				.mascotaNombre(mascota.nombre())
				.mascotaCodigo(mascota.codigo())
				.propietarioId(mascota.propietarioId())
				.propietarioNombre(mascota.propietarioNombre())
				.propietarioCorreo(mascota.propietarioCorreo())
				.veterinarioId(veterinarioId)
				.veterinarioNombre(horario.getVeterinarioNombre())
				.fecha(req.fecha())
				.hora(req.hora())
				.motivo(req.motivo().trim())
				.tipo(tipo)
				.estado(desdePortal ? EstadoCita.PENDIENTE_CONFIRMACION : EstadoCita.CONFIRMADA)
				.facturado(false)
				.build();

		Cita guardada = citaRepository.save(cita);
		auditoriaService.registrar("AGENDAR_CITA", guardada.getId(),
				"Cita " + guardada.getTipo() + " para " + guardada.getMascotaNombre() + " el " + guardada.getFecha()
						+ " " + guardada.getHora());
		return CitaResponse.de(guardada);
	}

	/**
	 * HU-025: Reprogramar o cancelar una cita.
	 */
	public CitaResponse reprogramarOCancelar(String id, ReprogramarOCancelarCitaRequest req) {
		Cita cita = obtenerEntidad(id);
		if (cita.getEstado() == EstadoCita.ATENDIDA || cita.getEstado() == EstadoCita.PENDIENTE_FACTURAR) {
			throw new ConflictoException("No se puede modificar una cita ya atendida");
		}

		boolean esCancelacion = Boolean.TRUE.equals(req.cancelar()) || req.estado() == EstadoCita.CANCELADA;
		if (esCancelacion) {
			if (req.motivoCancelacion() == null || req.motivoCancelacion().isBlank()) {
				throw new ValidacionException("El motivo de cancelación es obligatorio");
			}
			cita.setEstado(EstadoCita.CANCELADA);
			cita.setMotivoCancelacion(req.motivoCancelacion().trim());
			Cita guardada = citaRepository.save(cita);
			auditoriaService.registrar("CANCELAR_CITA", guardada.getId(),
					"Cancelada: " + guardada.getMotivoCancelacion());
			return CitaResponse.de(guardada);
		}

		LocalDate nuevaFecha = req.nuevaFecha() != null ? req.nuevaFecha() : cita.getFecha();
		LocalTime nuevaHora = req.nuevaHora() != null ? req.nuevaHora() : cita.getHora();
		String nuevoVet = req.nuevoVeterinarioId() != null && !req.nuevoVeterinarioId().isBlank()
				? req.nuevoVeterinarioId()
				: cita.getVeterinarioId();

		HorarioVeterinario horario = validarDisponibilidadCupoYFranja(nuevoVet, nuevaFecha, nuevaHora, cita.getId());
		cita.setFecha(nuevaFecha);
		cita.setHora(nuevaHora);
		cita.setVeterinarioId(nuevoVet);
		cita.setVeterinarioNombre(horario.getVeterinarioNombre());
		if (cita.getEstado() == EstadoCita.PENDIENTE_CONFIRMACION || cita.getEstado() == EstadoCita.CANCELADA) {
			cita.setEstado(EstadoCita.CONFIRMADA);
		}
		Cita guardada = citaRepository.save(cita);
		auditoriaService.registrar("REPROGRAMAR_CITA", guardada.getId(),
				"Reprogramada a " + nuevaFecha + " " + nuevaHora);
		return CitaResponse.de(guardada);
	}

	/**
	 * HU-026: Registrar llegada del paciente (check-in).
	 */
	public CitaResponse registrarLlegada(String id) {
		Cita cita = obtenerEntidad(id);
		if (cita.getEstado() == EstadoCita.CANCELADA || cita.getEstado() == EstadoCita.ATENDIDA) {
			throw new ConflictoException("La cita no admite registro de llegada en su estado actual: " + cita.getEstado());
		}
		cita.setEstado(EstadoCita.EN_ESPERA);
		cita.setHoraLlegada(LocalTime.now().truncatedTo(ChronoUnit.MINUTES));
		Cita guardada = citaRepository.save(cita);
		auditoriaService.registrar("CHECKIN_CITA", guardada.getId(),
				"Llegada registrada a las " + guardada.getHoraLlegada());
		return CitaResponse.de(guardada);
	}

	/**
	 * Cambio de estado usado por ms-historia-clinica (EN_ATENCION, ATENDIDA) o recepción (CONFIRMADA).
	 */
	public CitaResponse cambiarEstado(String id, CambiarEstadoCitaRequest req) {
		Cita cita = obtenerEntidad(id);
		cita.setEstado(req.estado());
		if (req.observaciones() != null && !req.observaciones().isBlank()) {
			cita.setObservaciones(req.observaciones().trim());
		}
		Cita guardada = citaRepository.save(cita);
		return CitaResponse.de(guardada);
	}

	/**
	 * HU-029: Finalizar servicio de peluquería con observaciones -> pasa a PENDIENTE_FACTURAR.
	 */
	public CitaResponse finalizarPeluqueria(String id, FinalizarPeluqueriaRequest req) {
		Cita cita = obtenerEntidad(id);
		if (cita.getEstado() == EstadoCita.CANCELADA) {
			throw new ConflictoException("No se puede finalizar un servicio cancelado");
		}
		cita.setTipo(TipoCita.PELUQUERIA);
		cita.setObservaciones(req.observaciones().trim());
		cita.setEstado(EstadoCita.PENDIENTE_FACTURAR);
		cita.setFacturado(false);
		Cita guardada = citaRepository.save(cita);
		auditoriaService.registrar("FINALIZAR_PELUQUERIA", guardada.getId(), guardada.getObservaciones());
		return CitaResponse.de(guardada);
	}

	public CitaResponse obtenerPorId(String id) {
		return CitaResponse.de(obtenerEntidad(id));
	}

	/**
	 * HU-027: Listar citas filtrando por veterinario, fecha, tipo o mascota, ordenadas por hora.
	 */
	public List<CitaResponse> listarCitas(String veterinarioId, LocalDate fecha, TipoCita tipo, String mascotaId) {
		List<Cita> citas;
		if (veterinarioId != null && !veterinarioId.isBlank() && fecha != null) {
			citas = citaRepository.findByVeterinarioIdAndFechaOrderByHoraAsc(veterinarioId, fecha);
		} else if (tipo != null && fecha != null) {
			citas = citaRepository.findByTipoAndFechaOrderByHoraAsc(tipo, fecha);
		} else if (fecha != null) {
			citas = citaRepository.findByFechaOrderByHoraAsc(fecha);
		} else if (veterinarioId != null && !veterinarioId.isBlank()) {
			citas = citaRepository.findByVeterinarioIdOrderByFechaDescHoraAsc(veterinarioId);
		} else if (mascotaId != null && !mascotaId.isBlank()) {
			citas = citaRepository.findByMascotaIdOrderByFechaDescHoraAsc(mascotaId);
		} else if (tipo != null) {
			citas = citaRepository.findByTipoOrderByFechaDescHoraAsc(tipo);
		} else {
			citas = citaRepository.findAll();
		}
		return citas.stream()
				.filter(c -> tipo == null || c.getTipo() == tipo)
				.filter(c -> mascotaId == null || mascotaId.isBlank() || mascotaId.equals(c.getMascotaId()))
				.map(CitaResponse::de)
				.toList();
	}

	public List<CitaResponse> listarMisCitasPortal() {
		UsuarioToken token = UsuarioActual.obtener();
		if (token.propietarioId() == null || token.propietarioId().isBlank()) {
			throw new AccesoDenegadoException("El usuario no tiene propietario asociado");
		}
		return citaRepository.findByPropietarioIdOrderByFechaDescHoraAsc(token.propietarioId()).stream()
				.map(CitaResponse::de)
				.toList();
	}

	public List<CitaResponse> listarPendientesFacturar(String mascotaId) {
		return citaRepository.findByMascotaIdAndTipoAndEstadoAndFacturadoFalse(
				mascotaId, TipoCita.PELUQUERIA, EstadoCita.PENDIENTE_FACTURAR)
				.stream()
				.map(CitaResponse::de)
				.toList();
	}

	public CitaResponse marcarFacturado(String id, MarcarFacturadoRequest req) {
		Cita cita = obtenerEntidad(id);
		cita.setFacturado(req != null ? req.valorEfectivo() : true);
		return CitaResponse.de(citaRepository.save(cita));
	}

	/**
	 * HU-072 / HU-073: Reporte de ocupación de cupos por veterinario y resumen de agenda.
	 */
	public ResumenAgendaResponse obtenerResumen(LocalDate desde, LocalDate hasta) {
		LocalDate inicio = desde != null ? desde : LocalDate.now();
		LocalDate fin = hasta != null ? hasta : inicio;
		long diasPeriodo = Math.max(1, ChronoUnit.DAYS.between(inicio, fin) + 1);

		List<Cita> citas = citaRepository.findByFechaBetween(inicio, fin);
		long atendidas = citas.stream()
				.filter(c -> c.getEstado() == EstadoCita.ATENDIDA || c.getEstado() == EstadoCita.PENDIENTE_FACTURAR)
				.count();
		long enEspera = citas.stream().filter(c -> c.getEstado() == EstadoCita.EN_ESPERA).count();
		long canceladas = citas.stream().filter(c -> c.getEstado() == EstadoCita.CANCELADA).count();
		long peluqueria = citas.stream()
				.filter(c -> c.getTipo() == TipoCita.PELUQUERIA && c.getEstado() != EstadoCita.CANCELADA)
				.count();

		List<OcupacionVeterinario> ocupacion = horarioRepository.findAll().stream()
				.map(h -> {
					long usadas = citas.stream()
							.filter(c -> h.getVeterinarioId().equals(c.getVeterinarioId())
									&& c.getEstado() != EstadoCita.CANCELADA)
							.count();
					long capacidadTotal = h.getCuposDiarios() * diasPeriodo;
					double pct = capacidadTotal == 0 ? 0.0
							: Math.round((usadas * 1000.0) / capacidadTotal) / 10.0;
					return new OcupacionVeterinario(
							h.getVeterinarioId(),
							h.getVeterinarioNombre(),
							h.getCuposDiarios(),
							usadas,
							pct);
				})
				.toList();

		return new ResumenAgendaResponse(inicio, fin, citas.size(), atendidas, enEspera, canceladas, peluqueria,
				ocupacion);
	}

	/**
	 * RN-03: Valida horario, franja libre y cupos disponibles.
	 */
	private HorarioVeterinario validarDisponibilidadCupoYFranja(String veterinarioId, LocalDate fecha, LocalTime hora,
			String citaExcluidaId) {
		HorarioVeterinario horario = horarioRepository.findByVeterinarioId(veterinarioId)
				.orElseThrow(() -> new RecursoNoEncontradoException(
						"No existe horario configurado para " + veterinarioId));

		if (horario.getDiasSemana() != null && !horario.getDiasSemana().isEmpty()
				&& !horario.getDiasSemana().contains(fecha.getDayOfWeek())) {
			throw new ReglaNegocioException("El veterinario no atiende el día " + fecha.getDayOfWeek());
		}

		if (hora.isBefore(horario.getHoraInicio()) || !hora.isBefore(horario.getHoraFin())) {
			throw new ReglaNegocioException("La hora solicitada está fuera del horario de atención ("
					+ horario.getHoraInicio() + " a " + horario.getHoraFin() + ")");
		}

		List<Cita> citasDelDia = citaRepository.findByVeterinarioIdAndFechaOrderByHoraAsc(veterinarioId, fecha)
				.stream()
				.filter(c -> c.getEstado() != EstadoCita.CANCELADA)
				.filter(c -> citaExcluidaId == null || !citaExcluidaId.equals(c.getId()))
				.toList();

		boolean franjaOcupada = citasDelDia.stream().anyMatch(c -> hora.equals(c.getHora()));
		if (franjaOcupada) {
			throw new ConflictoException("Franja no disponible");
		}

		if (citasDelDia.size() >= horario.getCuposDiarios()) {
			throw new ConflictoException("Sin cupos disponibles");
		}

		return horario;
	}

	private DisponibilidadVeterinarioResponse calcularDisponibilidad(HorarioVeterinario h, LocalDate fecha) {
		boolean atiende = h.getDiasSemana() == null || h.getDiasSemana().isEmpty()
				|| h.getDiasSemana().contains(fecha.getDayOfWeek());
		List<LocalTime> todasLasFranjas = generarFranjas(h);
		List<Cita> citasActivas = citaRepository.findByVeterinarioIdAndFechaOrderByHoraAsc(h.getVeterinarioId(), fecha)
				.stream()
				.filter(c -> c.getEstado() != EstadoCita.CANCELADA)
				.toList();

		int usados = citasActivas.size();
		int restantes = atiende ? Math.max(0, h.getCuposDiarios() - usados) : 0;
		Set<LocalTime> ocupadasSet = citasActivas.stream().map(Cita::getHora).collect(Collectors.toSet());
		List<LocalTime> ocupadas = citasActivas.stream().map(Cita::getHora).sorted().toList();
		List<LocalTime> libres = (!atiende || restantes == 0)
				? List.of()
				: todasLasFranjas.stream().filter(f -> !ocupadasSet.contains(f)).toList();

		return new DisponibilidadVeterinarioResponse(
				h.getVeterinarioId(),
				h.getVeterinarioNombre(),
				fecha,
				h.getTipo(),
				atiende,
				h.getCuposDiarios(),
				usados,
				restantes,
				libres,
				ocupadas);
	}

	public static List<LocalTime> generarFranjas(HorarioVeterinario h) {
		List<LocalTime> franjas = new ArrayList<>();
		if (h.getHoraInicio() == null || h.getHoraFin() == null || h.getDuracionCitaMin() <= 0) {
			return franjas;
		}
		LocalTime actual = h.getHoraInicio();
		while (actual.plusMinutes(h.getDuracionCitaMin()).compareTo(h.getHoraFin()) <= 0) {
			franjas.add(actual);
			actual = actual.plusMinutes(h.getDuracionCitaMin());
		}
		return franjas;
	}

	private Cita obtenerEntidad(String id) {
		return citaRepository.findById(id)
				.orElseThrow(() -> new RecursoNoEncontradoException("Cita no encontrada"));
	}
}

