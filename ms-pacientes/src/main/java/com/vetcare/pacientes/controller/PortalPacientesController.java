package com.vetcare.pacientes.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vetcare.pacientes.dto.MascotaResponse;
import com.vetcare.pacientes.dto.PanelPropietarioResponse;
import com.vetcare.pacientes.service.MascotaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Endpoints del portal del propietario en ms-pacientes (HU-071).
 */
@RestController
@RequestMapping("/api/portal")
@Tag(name = "Portal del Propietario", description = "Consulta de mascotas y panel del propietario autenticado (HU-071)")
public class PortalPacientesController {

	private final MascotaService mascotaService;

	public PortalPacientesController(MascotaService mascotaService) {
		this.mascotaService = mascotaService;
	}

	@GetMapping("/mascotas")
	@PreAuthorize("hasAnyRole('PROPIETARIO','ADMINISTRADOR')")
	@Operation(summary = "Consultar las mascotas del propietario autenticado")
	@ApiResponse(responseCode = "200", description = "Mascotas del propietario")
	@ApiResponse(responseCode = "403", description = "Sin propietario asociado")
	public List<MascotaResponse> misMascotas() {
		return mascotaService.listarMisMascotasPortal();
	}

	@GetMapping("/panel")
	@PreAuthorize("hasAnyRole('PROPIETARIO','ADMINISTRADOR')")
	@Operation(summary = "Ver panel con mis mascotas, próximas citas y vacunas pendientes (HU-071)")
	@ApiResponse(responseCode = "200", description = "Panel consolidado del propietario")
	@ApiResponse(responseCode = "403", description = "Sin propietario asociado")
	public PanelPropietarioResponse panel() {
		return mascotaService.obtenerPanelPropietario();
	}
}

