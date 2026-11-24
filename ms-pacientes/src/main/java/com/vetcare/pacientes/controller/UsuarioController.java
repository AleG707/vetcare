package com.vetcare.pacientes.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.vetcare.common.security.Rol;
import com.vetcare.pacientes.dto.CambiarContrasenaRequest;
import com.vetcare.pacientes.dto.CrearUsuarioRequest;
import com.vetcare.pacientes.dto.EstadoUsuarioRequest;
import com.vetcare.pacientes.dto.UsuarioResponse;
import com.vetcare.pacientes.service.UsuarioService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Administración de usuarios y cambio de contraseña (HU-001, HU-004, HU-005, HU-006, HU-010).
 */
@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "Usuarios", description = "Gestión de usuarios del personal y cambio de contraseña (HU-001 a HU-006)")
public class UsuarioController {

	private final UsuarioService usuarioService;

	public UsuarioController(UsuarioService usuarioService) {
		this.usuarioService = usuarioService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('ADMINISTRADOR')")
	@Operation(summary = "Crear un usuario del personal con un rol asignado (HU-001)")
	@ApiResponse(responseCode = "201", description = "Usuario creado y activo")
	@ApiResponse(responseCode = "400", description = "Datos inválidos")
	@ApiResponse(responseCode = "403", description = "Sin permiso")
	@ApiResponse(responseCode = "409", description = "El correo ya está registrado")
	public UsuarioResponse crear(@Valid @RequestBody CrearUsuarioRequest request) {
		return usuarioService.crear(request);
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('ADMINISTRADOR','RECEPCIONISTA','VETERINARIO','PELUQUERIA','PROPIETARIO')")
	@Operation(summary = "Consultar usuarios filtrando por rol y estado (HU-006)",
			description = "Permite filtrar por rol (p. ej. VETERINARIO para formularios de agenda) y estado activo, "
					+ "paginado de a 10 por defecto.")
	@ApiResponse(responseCode = "200", description = "Lista paginada de usuarios")
	public List<UsuarioResponse> listar(
			@RequestParam(required = false) Rol rol,
			@RequestParam(required = false) Boolean estado,
			@RequestParam(defaultValue = "0") int pagina,
			@RequestParam(defaultValue = "10") int tamano) {
		return usuarioService.listar(rol, estado, pagina, tamano);
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMINISTRADOR','RECEPCIONISTA','VETERINARIO')")
	@Operation(summary = "Obtener un usuario por su id")
	@ApiResponse(responseCode = "200", description = "Usuario encontrado")
	@ApiResponse(responseCode = "404", description = "Usuario no encontrado")
	public UsuarioResponse obtener(@PathVariable String id) {
		return usuarioService.obtenerPorId(id);
	}

	@PatchMapping("/{id}/estado")
	@PreAuthorize("hasRole('ADMINISTRADOR')")
	@Operation(summary = "Activar o desactivar un usuario del personal (HU-004)")
	@ApiResponse(responseCode = "200", description = "Estado actualizado")
	@ApiResponse(responseCode = "404", description = "Usuario no encontrado")
	public UsuarioResponse cambiarEstado(@PathVariable String id, @Valid @RequestBody EstadoUsuarioRequest request) {
		return usuarioService.cambiarEstado(id, request);
	}

	@PutMapping("/me/contrasena")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Cambiar mi contraseña (HU-005)")
	@ApiResponse(responseCode = "200", description = "Contraseña actualizada cifrada con BCrypt")
	@ApiResponse(responseCode = "400", description = "Contraseña actual incorrecta o nueva débil")
	public Map<String, String> cambiarContrasena(@Valid @RequestBody CambiarContrasenaRequest request) {
		usuarioService.cambiarMiContrasena(request);
		return Map.of("mensaje", "Contraseña actualizada correctamente");
	}
}

