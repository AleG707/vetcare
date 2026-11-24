package com.vetcare.pacientes.controller;

import java.util.List;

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

import com.vetcare.pacientes.dto.AlertasMascotaRequest;
import com.vetcare.pacientes.dto.EstadoMascotaRequest;
import com.vetcare.pacientes.dto.MascotaRequest;
import com.vetcare.pacientes.dto.MascotaResponse;
import com.vetcare.pacientes.dto.ReporteEspeciesResponse;
import com.vetcare.pacientes.dto.TransferirMascotaRequest;
import com.vetcare.pacientes.service.MascotaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Endpoints de mascotas (HU-012, HU-016 a HU-020).
 */
@RestController
@RequestMapping("/api/mascotas")
@Tag(name = "Mascotas", description = "Registro de mascotas, alertas clínicas, estado, transferencia y reportes (HU-012 a HU-020)")
public class MascotaController {

	private final MascotaService mascotaService;

	public MascotaController(MascotaService mascotaService) {
		this.mascotaService = mascotaService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('RECEPCIONISTA','ADMINISTRADOR')")
	@Operation(summary = "Registrar una mascota asociada a su propietario (HU-012)")
	@ApiResponse(responseCode = "201", description = "Mascota registrada con código único e historia clínica vacía")
	@ApiResponse(responseCode = "400", description = "Datos inválidos")
	@ApiResponse(responseCode = "404", description = "Propietario no encontrado")
	public MascotaResponse registrar(@Valid @RequestBody MascotaRequest request) {
		return mascotaService.registrar(request);
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('RECEPCIONISTA','VETERINARIO','AUXILIAR','LABORATORIO','FARMACIA','PELUQUERIA','CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Listar mascotas")
	@ApiResponse(responseCode = "200", description = "Lista de mascotas")
	public List<MascotaResponse> listar(@RequestParam(required = false) Boolean soloActivas) {
		return mascotaService.listarTodas(soloActivas);
	}

	@GetMapping("/{id}")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Obtener una mascota por su id")
	@ApiResponse(responseCode = "200", description = "Mascota encontrada")
	@ApiResponse(responseCode = "404", description = "Mascota no encontrada")
	public MascotaResponse obtener(@PathVariable String id) {
		return mascotaService.obtenerPorId(id);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAnyRole('RECEPCIONISTA','ADMINISTRADOR')")
	@Operation(summary = "Actualizar los datos básicos de una mascota")
	@ApiResponse(responseCode = "200", description = "Mascota actualizada")
	@ApiResponse(responseCode = "404", description = "Mascota o propietario no encontrado")
	public MascotaResponse actualizar(@PathVariable String id, @Valid @RequestBody MascotaRequest request) {
		return mascotaService.actualizar(id, request);
	}

	@PatchMapping("/{id}/alertas")
	@PreAuthorize("hasAnyRole('VETERINARIO','ADMINISTRADOR')")
	@Operation(summary = "Registrar alergias y condiciones crónicas de la mascota (HU-016)")
	@ApiResponse(responseCode = "200", description = "Alertas actualizadas")
	@ApiResponse(responseCode = "404", description = "Mascota no encontrada")
	public MascotaResponse actualizarAlertas(@PathVariable String id, @RequestBody AlertasMascotaRequest request) {
		return mascotaService.actualizarAlertas(id, request);
	}

	@PatchMapping("/{id}/estado")
	@PreAuthorize("hasAnyRole('RECEPCIONISTA','ADMINISTRADOR')")
	@Operation(summary = "Inactivar una mascota o registrar su fallecimiento (HU-017)")
	@ApiResponse(responseCode = "200", description = "Estado actualizado")
	@ApiResponse(responseCode = "404", description = "Mascota no encontrada")
	public MascotaResponse cambiarEstado(@PathVariable String id, @Valid @RequestBody EstadoMascotaRequest request) {
		return mascotaService.cambiarEstado(id, request);
	}

	@PatchMapping("/{id}/propietario")
	@PreAuthorize("hasAnyRole('RECEPCIONISTA','ADMINISTRADOR')")
	@Operation(summary = "Transferir una mascota a otro propietario (HU-018)")
	@ApiResponse(responseCode = "200", description = "Mascota transferida conservando historial")
	@ApiResponse(responseCode = "404", description = "Mascota o nuevo propietario no encontrado")
	public MascotaResponse transferir(@PathVariable String id, @Valid @RequestBody TransferirMascotaRequest request) {
		return mascotaService.transferirPropietario(id, request);
	}

	@GetMapping("/reportes/especies")
	@PreAuthorize("hasRole('ADMINISTRADOR')")
	@Operation(summary = "Consultar reporte de mascotas activas por especie y raza (HU-019)")
	@ApiResponse(responseCode = "200", description = "Totales por especie y raza")
	public ReporteEspeciesResponse reporteEspecies() {
		return mascotaService.reportePorEspecies();
	}
}

