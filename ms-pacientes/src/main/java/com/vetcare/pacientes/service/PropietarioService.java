package com.vetcare.pacientes.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.vetcare.common.auditoria.AuditoriaService;
import com.vetcare.common.exception.ConflictoException;
import com.vetcare.common.exception.RecursoNoEncontradoException;
import com.vetcare.pacientes.dto.PropietarioRequest;
import com.vetcare.pacientes.dto.PropietarioResponse;
import com.vetcare.pacientes.model.Propietario;
import com.vetcare.pacientes.repository.PropietarioRepository;

/**
 * Gestión de propietarios (HU-011, HU-013, HU-014).
 */
@Service
public class PropietarioService {

	private final PropietarioRepository propietarioRepository;
	private final AuditoriaService auditoriaService;

	public PropietarioService(PropietarioRepository propietarioRepository, AuditoriaService auditoriaService) {
		this.propietarioRepository = propietarioRepository;
		this.auditoriaService = auditoriaService;
	}

	public PropietarioResponse registrar(PropietarioRequest req) {
		String documento = req.documento().trim();
		if (propietarioRepository.existsByDocumento(documento)) {
			throw new ConflictoException("Propietario ya registrado");
		}
		Propietario propietario = Propietario.builder()
				.documento(documento)
				.nombre(req.nombre().trim())
				.telefono(req.telefono().trim())
				.correo(req.correo().trim().toLowerCase())
				.direccion(req.direccion().trim())
				.fechaRegistro(LocalDateTime.now())
				.build();
		Propietario guardado = propietarioRepository.save(propietario);
		auditoriaService.registrar("CREAR_PROPIETARIO", guardado.getId(),
				"Propietario registrado con documento " + guardado.getDocumento());
		return PropietarioResponse.de(guardado);
	}

	public List<PropietarioResponse> buscar(String q, int pagina, int tamano) {
		Pageable pageable = PageRequest.of(Math.max(pagina, 0), Math.min(Math.max(tamano, 1), 100),
				Sort.by(Sort.Direction.ASC, "nombre"));
		Page<Propietario> resultado;
		if (q == null || q.isBlank()) {
			resultado = propietarioRepository.findAll(pageable);
		} else {
			String patron = java.util.regex.Pattern.quote(q.trim());
			resultado = propietarioRepository.buscarPorDocumentoONombre(patron, pageable);
		}
		return resultado.getContent().stream().map(PropietarioResponse::de).toList();
	}

	public PropietarioResponse obtenerPorId(String id) {
		return PropietarioResponse.de(obtenerEntidad(id));
	}

	public Propietario obtenerEntidad(String id) {
		return propietarioRepository.findById(id)
				.orElseThrow(() -> new RecursoNoEncontradoException("Propietario no encontrado"));
	}

	public PropietarioResponse actualizar(String id, PropietarioRequest req) {
		Propietario existente = obtenerEntidad(id);
		String nuevoDoc = req.documento().trim();
		if (propietarioRepository.existsByDocumentoAndIdNot(nuevoDoc, id)) {
			throw new ConflictoException("El documento ya pertenece a otro propietario");
		}
		existente.setDocumento(nuevoDoc);
		existente.setNombre(req.nombre().trim());
		existente.setTelefono(req.telefono().trim());
		existente.setCorreo(req.correo().trim().toLowerCase());
		existente.setDireccion(req.direccion().trim());
		existente.setFechaModificacion(LocalDateTime.now());
		Propietario guardado = propietarioRepository.save(existente);
		auditoriaService.registrar("ACTUALIZAR_PROPIETARIO", guardado.getId(), "Actualización de datos de contacto");
		return PropietarioResponse.de(guardado);
	}
}

