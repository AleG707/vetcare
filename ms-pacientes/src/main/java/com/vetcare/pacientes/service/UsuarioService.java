package com.vetcare.pacientes.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.vetcare.common.auditoria.AuditoriaService;
import com.vetcare.common.exception.ConflictoException;
import com.vetcare.common.exception.RecursoNoEncontradoException;
import com.vetcare.common.exception.ValidacionException;
import com.vetcare.common.security.Rol;
import com.vetcare.common.security.UsuarioActual;
import com.vetcare.pacientes.dto.CambiarContrasenaRequest;
import com.vetcare.pacientes.dto.CrearUsuarioRequest;
import com.vetcare.pacientes.dto.EstadoUsuarioRequest;
import com.vetcare.pacientes.dto.UsuarioResponse;
import com.vetcare.pacientes.model.Usuario;
import com.vetcare.pacientes.repository.UsuarioRepository;

/**
 * Gestión de usuarios del personal (HU-001, HU-004, HU-005, HU-006).
 */
@Service
public class UsuarioService {

	private final UsuarioRepository usuarioRepository;
	private final PasswordEncoder passwordEncoder;
	private final AuditoriaService auditoriaService;

	public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder,
			AuditoriaService auditoriaService) {
		this.usuarioRepository = usuarioRepository;
		this.passwordEncoder = passwordEncoder;
		this.auditoriaService = auditoriaService;
	}

	public UsuarioResponse crear(CrearUsuarioRequest req) {
		String correo = req.correo().trim().toLowerCase();
		if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
			throw new ConflictoException("El correo ya está registrado");
		}
		Usuario usuario = Usuario.builder()
				.nombre(req.nombre().trim())
				.correo(correo)
				.contrasenaHash(passwordEncoder.encode(req.contrasena()))
				.rol(req.rol())
				.activo(true)
				.propietarioId(req.propietarioId())
				.proveedorId(req.proveedorId())
				.build();
		Usuario guardado = usuarioRepository.save(usuario);
		auditoriaService.registrar("CREAR_USUARIO", guardado.getId(),
				"Usuario creado con rol " + guardado.getRol() + " (" + guardado.getCorreo() + ")");
		return UsuarioResponse.de(guardado);
	}

	public UsuarioResponse cambiarEstado(String id, EstadoUsuarioRequest req) {
		Usuario usuario = usuarioRepository.findById(id)
				.orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
		usuario.setActivo(req.activo());
		Usuario guardado = usuarioRepository.save(usuario);
		auditoriaService.registrar("CAMBIAR_ESTADO_USUARIO", guardado.getId(),
				"Estado cambiado a " + (guardado.isActivo() ? "ACTIVO" : "INACTIVO"));
		return UsuarioResponse.de(guardado);
	}

	public void cambiarMiContrasena(CambiarContrasenaRequest req) {
		String usuarioId = UsuarioActual.obtener().id();
		Usuario usuario = usuarioRepository.findById(usuarioId)
				.orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
		if (!passwordEncoder.matches(req.contrasenaActual(), usuario.getContrasenaHash())) {
			throw new ValidacionException("La contraseña actual es incorrecta");
		}
		usuario.setContrasenaHash(passwordEncoder.encode(req.contrasenaNueva()));
		usuarioRepository.save(usuario);
		auditoriaService.registrar("CAMBIAR_CONTRASENA", usuario.getId(), "Cambio de contraseña propio");
	}

	public List<UsuarioResponse> listar(Rol rol, Boolean estado, int pagina, int tamano) {
		Pageable pageable = PageRequest.of(Math.max(pagina, 0), Math.min(Math.max(tamano, 1), 100),
				Sort.by(Sort.Direction.ASC, "nombre"));
		Page<Usuario> resultado;
		if (rol != null && estado != null) {
			resultado = usuarioRepository.findByRolAndActivo(rol, estado, pageable);
		} else if (rol != null) {
			resultado = usuarioRepository.findByRol(rol, pageable);
		} else if (estado != null) {
			resultado = usuarioRepository.findByActivo(estado, pageable);
		} else {
			resultado = usuarioRepository.findAll(pageable);
		}
		return resultado.getContent().stream().map(UsuarioResponse::de).toList();
	}

	public UsuarioResponse obtenerPorId(String id) {
		return usuarioRepository.findById(id)
				.map(UsuarioResponse::de)
				.orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
	}
}

