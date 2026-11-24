package com.vetcare.pacientes.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.vetcare.common.auditoria.AuditoriaService;
import com.vetcare.common.exception.AccesoDenegadoException;
import com.vetcare.common.exception.RecursoNoEncontradoException;
import com.vetcare.common.exception.ValidacionException;
import com.vetcare.common.security.Rol;
import com.vetcare.common.security.UsuarioActual;
import com.vetcare.common.security.UsuarioToken;
import com.vetcare.pacientes.client.ServiciosRemotosPacientesClient;
import com.vetcare.pacientes.dto.AlertasMascotaRequest;
import com.vetcare.pacientes.dto.EstadoMascotaRequest;
import com.vetcare.pacientes.dto.MascotaRequest;
import com.vetcare.pacientes.dto.MascotaResponse;
import com.vetcare.pacientes.dto.PanelPropietarioResponse;
import com.vetcare.pacientes.dto.PropietarioResponse;
import com.vetcare.pacientes.dto.ReporteEspeciesResponse;
import com.vetcare.pacientes.dto.ReporteEspeciesResponse.EspecieResumen;
import com.vetcare.pacientes.dto.TransferirMascotaRequest;
import com.vetcare.pacientes.model.CambioPropietario;
import com.vetcare.pacientes.model.EstadoMascota;
import com.vetcare.pacientes.model.Mascota;
import com.vetcare.pacientes.model.Propietario;
import com.vetcare.pacientes.repository.MascotaRepository;
import com.vetcare.pacientes.repository.PropietarioRepository;

/**
 * Gestión de mascotas, alertas médicas, transferencias, reportes y portal del propietario
 * (HU-012, HU-015, HU-016, HU-017, HU-018, HU-019, HU-071).
 */
@Service
public class MascotaService {

	private final MascotaRepository mascotaRepository;
	private final PropietarioRepository propietarioRepository;
	private final ServiciosRemotosPacientesClient remotosClient;
	private final AuditoriaService auditoriaService;

	public MascotaService(MascotaRepository mascotaRepository, PropietarioRepository propietarioRepository,
			ServiciosRemotosPacientesClient remotosClient, AuditoriaService auditoriaService) {
		this.mascotaRepository = mascotaRepository;
		this.propietarioRepository = propietarioRepository;
		this.remotosClient = remotosClient;
		this.auditoriaService = auditoriaService;
	}

	public MascotaResponse registrar(MascotaRequest req) {
		Propietario propietario = propietarioRepository.findById(req.propietarioId())
				.orElseThrow(() -> new RecursoNoEncontradoException("Propietario no encontrado"));

		String codigo = generarSiguienteCodigo();
		Mascota mascota = Mascota.builder()
				.codigo(codigo)
				.nombre(req.nombre().trim())
				.especie(req.especie().trim())
				.raza(req.raza().trim())
				.sexo(req.sexo().trim())
				.fechaNacimiento(req.fechaNacimiento())
				.pesoKg(req.pesoKg())
				.propietarioId(propietario.getId())
				.alergias(limpiarLista(req.alergias()))
				.condicionesCronicas(limpiarLista(req.condicionesCronicas()))
				.estado(EstadoMascota.ACTIVA)
				.build();

		Mascota guardada = mascotaRepository.save(mascota);
		remotosClient.inicializarHistoriaClinica(guardada.getId());
		auditoriaService.registrar("CREAR_MASCOTA", guardada.getId(),
				"Mascota registrada " + guardada.getCodigo() + " (" + guardada.getNombre() + ")");
		return MascotaResponse.de(guardada, propietario);
	}

	public MascotaResponse actualizar(String id, MascotaRequest req) {
		Mascota mascota = obtenerEntidad(id);
		Propietario propietario = propietarioRepository.findById(req.propietarioId())
				.orElseThrow(() -> new RecursoNoEncontradoException("Propietario no encontrado"));
		mascota.setNombre(req.nombre().trim());
		mascota.setEspecie(req.especie().trim());
		mascota.setRaza(req.raza().trim());
		mascota.setSexo(req.sexo().trim());
		mascota.setFechaNacimiento(req.fechaNacimiento());
		mascota.setPesoKg(req.pesoKg());
		mascota.setPropietarioId(propietario.getId());
		if (req.alergias() != null) {
			mascota.setAlergias(limpiarLista(req.alergias()));
		}
		if (req.condicionesCronicas() != null) {
			mascota.setCondicionesCronicas(limpiarLista(req.condicionesCronicas()));
		}
		Mascota guardada = mascotaRepository.save(mascota);
		return MascotaResponse.de(guardada, propietario);
	}

	public MascotaResponse obtenerPorId(String id) {
		Mascota mascota = obtenerEntidad(id);
		UsuarioToken token = UsuarioActual.buscar().orElse(null);
		if (token != null && token.rol() == Rol.PROPIETARIO
				&& (token.propietarioId() == null || !token.propietarioId().equals(mascota.getPropietarioId()))) {
			throw new AccesoDenegadoException("Acceso denegado: la mascota no pertenece al propietario autenticado");
		}
		Propietario propietario = propietarioRepository.findById(mascota.getPropietarioId()).orElse(null);
		return MascotaResponse.de(mascota, propietario);
	}

	public List<MascotaResponse> listarTodas(Boolean soloActivas) {
		List<Mascota> mascotas = Boolean.TRUE.equals(soloActivas)
				? mascotaRepository.findByEstado(EstadoMascota.ACTIVA)
				: mascotaRepository.findAll();
		Map<String, Propietario> propietarios = propietarioRepository.findAll().stream()
				.collect(Collectors.toMap(Propietario::getId, p -> p));
		return mascotas.stream()
				.map(m -> MascotaResponse.de(m, propietarios.get(m.getPropietarioId())))
				.toList();
	}

	/**
	 * HU-015: Lista las mascotas de un propietario (por defecto solo las activas, con opción de incluir todas).
	 */
	public List<MascotaResponse> listarPorPropietario(String propietarioId, boolean incluirInactivas) {
		Propietario propietario = propietarioRepository.findById(propietarioId)
				.orElseThrow(() -> new RecursoNoEncontradoException("Propietario no encontrado"));
		List<Mascota> mascotas = incluirInactivas
				? mascotaRepository.findByPropietarioId(propietarioId)
				: mascotaRepository.findByPropietarioIdAndEstado(propietarioId, EstadoMascota.ACTIVA);
		return mascotas.stream()
				.map(m -> MascotaResponse.de(m, propietario))
				.toList();
	}

	/**
	 * HU-016: Registrar alergias y condiciones crónicas.
	 */
	public MascotaResponse actualizarAlertas(String id, AlertasMascotaRequest req) {
		Mascota mascota = obtenerEntidad(id);
		if (req.alergias() != null) {
			mascota.setAlergias(limpiarLista(req.alergias()));
		}
		if (req.condicionesCronicas() != null) {
			mascota.setCondicionesCronicas(limpiarLista(req.condicionesCronicas()));
		}
		Mascota guardada = mascotaRepository.save(mascota);
		Propietario propietario = propietarioRepository.findById(guardada.getPropietarioId()).orElse(null);
		auditoriaService.registrar("ACTUALIZAR_ALERTAS_MASCOTA", guardada.getId(),
				"Alergias: " + guardada.getAlergias() + ", Crónicas: " + guardada.getCondicionesCronicas());
		return MascotaResponse.de(guardada, propietario);
	}

	/**
	 * HU-017: Inactivar una mascota o registrar su fallecimiento.
	 */
	public MascotaResponse cambiarEstado(String id, EstadoMascotaRequest req) {
		Mascota mascota = obtenerEntidad(id);
		mascota.setEstado(req.estado());
		mascota.setMotivoInactivacion(req.motivo());
		Mascota guardada = mascotaRepository.save(mascota);
		Propietario propietario = propietarioRepository.findById(guardada.getPropietarioId()).orElse(null);
		auditoriaService.registrar("ESTADO_MASCOTA", guardada.getId(),
				"Estado cambiado a " + req.estado() + (req.motivo() != null ? " (" + req.motivo() + ")" : ""));
		return MascotaResponse.de(guardada, propietario);
	}

	/**
	 * HU-018: Transferir una mascota a otro propietario conservando el historial.
	 */
	public MascotaResponse transferirPropietario(String id, TransferirMascotaRequest req) {
		Mascota mascota = obtenerEntidad(id);
		if (mascota.getPropietarioId().equals(req.nuevoPropietarioId())) {
			throw new ValidacionException("El nuevo propietario debe ser distinto al actual");
		}
		Propietario nuevo = propietarioRepository.findById(req.nuevoPropietarioId())
				.orElseThrow(() -> new RecursoNoEncontradoException("Propietario destino no encontrado"));
		Propietario anterior = propietarioRepository.findById(mascota.getPropietarioId()).orElse(null);

		if (mascota.getHistorialPropietarios() == null) {
			mascota.setHistorialPropietarios(new ArrayList<>());
		}
		mascota.getHistorialPropietarios().add(CambioPropietario.builder()
				.propietarioAnteriorId(mascota.getPropietarioId())
				.propietarioAnteriorNombre(anterior != null ? anterior.getNombre() : null)
				.propietarioNuevoId(nuevo.getId())
				.fechaCambio(LocalDateTime.now())
				.observacion(req.observacion())
				.build());
		mascota.setPropietarioId(nuevo.getId());
		Mascota guardada = mascotaRepository.save(mascota);
		auditoriaService.registrar("TRANSFERIR_MASCOTA", guardada.getId(),
				"Transferida a propietario " + nuevo.getDocumento() + " (" + nuevo.getNombre() + ")");
		return MascotaResponse.de(guardada, nuevo);
	}

	/**
	 * HU-019: Reporte de mascotas activas por especie y raza.
	 */
	public ReporteEspeciesResponse reportePorEspecies() {
		List<Mascota> activas = mascotaRepository.findByEstado(EstadoMascota.ACTIVA);
		Map<String, List<Mascota>> porEspecie = activas.stream()
				.collect(Collectors.groupingBy(m -> m.getEspecie() != null ? m.getEspecie() : "Sin especie",
						LinkedHashMap::new, Collectors.toList()));

		List<EspecieResumen> resumen = porEspecie.entrySet().stream()
				.map(e -> {
					Map<String, Long> porRaza = e.getValue().stream()
							.collect(Collectors.groupingBy(
									m -> m.getRaza() != null ? m.getRaza() : "Sin raza",
									LinkedHashMap::new,
									Collectors.counting()));
					return new EspecieResumen(e.getKey(), e.getValue().size(), porRaza);
				})
				.toList();
		return new ReporteEspeciesResponse(activas.size(), resumen);
	}

	/**
	 * Portal del propietario: devuelve solo las mascotas del propietario del token.
	 */
	public List<MascotaResponse> listarMisMascotasPortal() {
		String propietarioId = obtenerPropietarioIdToken();
		return listarPorPropietario(propietarioId, false);
	}

	/**
	 * HU-071: Panel del propietario con sus mascotas, próximas citas y vacunas pendientes.
	 */
	public PanelPropietarioResponse obtenerPanelPropietario() {
		String propietarioId = obtenerPropietarioIdToken();
		Propietario propietario = propietarioRepository.findById(propietarioId)
				.orElseThrow(() -> new RecursoNoEncontradoException("Propietario no encontrado"));
		List<MascotaResponse> mascotas = listarPorPropietario(propietarioId, false);
		List<Map<String, Object>> citas = remotosClient.consultarCitasPortal();
		List<Map<String, Object>> vacunas = new ArrayList<>();
		for (MascotaResponse m : mascotas) {
			vacunas.addAll(remotosClient.consultarVacunasMascotaPortal(m.id()));
		}
		return new PanelPropietarioResponse(PropietarioResponse.de(propietario), mascotas, citas, vacunas);
	}

	private String obtenerPropietarioIdToken() {
		UsuarioToken token = UsuarioActual.obtener();
		if (token.propietarioId() == null || token.propietarioId().isBlank()) {
			throw new AccesoDenegadoException("El usuario autenticado no tiene un propietario asociado");
		}
		return token.propietarioId();
	}

	private Mascota obtenerEntidad(String id) {
		return mascotaRepository.findById(id)
				.orElseThrow(() -> new RecursoNoEncontradoException("Mascota no encontrada"));
	}

	private String generarSiguienteCodigo() {
		long total = mascotaRepository.count() + 1;
		String candidato = String.format("M-%04d", total);
		while (mascotaRepository.findByCodigo(candidato).isPresent()) {
			total++;
			candidato = String.format("M-%04d", total);
		}
		return candidato;
	}

	private static List<String> limpiarLista(List<String> items) {
		if (items == null) {
			return new ArrayList<>();
		}
		return items.stream()
				.filter(s -> s != null && !s.isBlank())
				.map(String::trim)
				.distinct()
				.collect(Collectors.toCollection(ArrayList::new));
	}
}

