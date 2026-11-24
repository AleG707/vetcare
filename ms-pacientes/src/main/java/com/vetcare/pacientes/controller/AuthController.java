package com.vetcare.pacientes.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vetcare.pacientes.dto.LoginRequest;
import com.vetcare.pacientes.dto.LoginResponse;
import com.vetcare.pacientes.dto.UsuarioResponse;
import com.vetcare.pacientes.service.AuthService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Endpoints de autenticación y perfil propio (HU-002, HU-004, HU-010).
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticación", description = "Inicio de sesión con JWT y consulta del usuario autenticado (HU-002, HU-010)")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/login")
	@Operation(summary = "Iniciar sesión con correo y contraseña",
			description = "Devuelve un token JWT firmado con HS256, su fecha de expiración y los datos del usuario.")
	@ApiResponse(responseCode = "200", description = "Inicio de sesión exitoso")
	@ApiResponse(responseCode = "400", description = "Datos de entrada inválidos")
	@ApiResponse(responseCode = "401", description = "Credenciales inválidas o usuario inactivo")
	public LoginResponse login(@Valid @RequestBody LoginRequest request) {
		return authService.login(request);
	}

	@GetMapping("/me")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Obtener los datos del usuario del token actual")
	@ApiResponse(responseCode = "200", description = "Datos del usuario autenticado")
	@ApiResponse(responseCode = "401", description = "Token ausente o inválido")
	public UsuarioResponse me() {
		return authService.obtenerUsuarioActual();
	}
}

