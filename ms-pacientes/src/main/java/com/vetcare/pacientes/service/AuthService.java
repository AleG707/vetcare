package com.vetcare.pacientes.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.vetcare.common.auditoria.AuditoriaService;
import com.vetcare.common.exception.NoAutenticadoException;
import com.vetcare.common.exception.RecursoNoEncontradoException;
import com.vetcare.common.security.JwtService;
import com.vetcare.common.security.JwtService.TokenGenerado;
import com.vetcare.common.security.UsuarioActual;
import com.vetcare.common.security.UsuarioToken;
import com.vetcare.pacientes.dto.LoginRequest;
import com.vetcare.pacientes.dto.LoginResponse;
import com.vetcare.pacientes.dto.UsuarioResponse;
import com.vetcare.pacientes.model.Usuario;
import com.vetcare.pacientes.repository.UsuarioRepository;

/**
 * Autenticación y emisión de JWT (HU-002, HU-004, HU-009).
 */
@Service
public class AuthService {

	private final UsuarioRepository usuarioRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final AuditoriaService auditoriaService;

	public AuthService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
			AuditoriaService auditoriaService) {
		this.usuarioRepository = usuarioRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.auditoriaService = auditoriaService;
	}

	public LoginResponse login(LoginRequest req) {
		Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(req.correo().trim())
				.orElseThrow(() -> new NoAutenticadoException("Credenciales inválidas"));

		if (!passwordEncoder.matches(req.contrasena(), usuario.getContrasenaHash())) {
			throw new NoAutenticadoException("Credenciales inválidas");
		}

		if (!usuario.isActivo()) {
			throw new NoAutenticadoException("Usuario inactivo");
		}

		UsuarioToken datosToken = new UsuarioToken(
				usuario.getId(),
				usuario.getCorreo(),
				usuario.getNombre(),
				usuario.getRol(),
				usuario.getPropietarioId(),
				usuario.getProveedorId());
		TokenGenerado token = jwtService.generarToken(datosToken);

		auditoriaService.registrar(
				usuario.getId(),
				datosToken.descripcion(),
				usuario.getRol().name(),
				"LOGIN",
				usuario.getId(),
				"Inicio de sesión exitoso");

		return new LoginResponse(token.token(), "Bearer", token.expiraEn(), UsuarioResponse.de(usuario));
	}

	public UsuarioResponse obtenerUsuarioActual() {
		UsuarioToken actual = UsuarioActual.obtener();
		return usuarioRepository.findById(actual.id())
				.map(UsuarioResponse::de)
				.orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
	}
}

