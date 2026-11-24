package com.vetcare.historia.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.vetcare.historia.dto.AlertaVacunaResponse;
import com.vetcare.historia.dto.AltaHospitalariaRequest;
import com.vetcare.historia.dto.EsquemaVacunacionRequest;
import com.vetcare.historia.dto.EsquemaVacunacionResponse;
import com.vetcare.historia.dto.EvolucionHospitalizacionRequest;
import com.vetcare.historia.dto.HospitalizarRequest;
import com.vetcare.historia.model.EstadoHospitalizacion;
import com.vetcare.historia.model.Hospitalizacion;
import com.vetcare.historia.service.HistoriaClinicaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Endpoints de esquemas y alertas de vacunación (RN-01) y hospitalización (HU-036, HU-038, HU-047 a HU-049).
 */
@RestController
@Tag(name = "Vacunación y Hospitalización", description = "Esquemas de vacunación (RN-01), alertas y hospitalizaciones")
public class VacunacionYHospitalizacionController {

	private final HistoriaClinicaService historiaService;

	public VacunacionYHospitalizacionController(HistoriaClinicaService historiaService) {
		this.historiaService = historiaService;
	}

	@PostMapping("/api/esquemas-vacunacion")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('VETERINARIO','ADMINISTRADOR')")
	@Operation(summary = "Definir esquema de vacunación por especie (HU-036, RN-01)")
	@ApiResponse(responseCode = "201", description = "Esquema registrado")
	public EsquemaVacunacionResponse definirEsquema(@Valid @RequestBody EsquemaVacunacionRequest request) {
		return historiaService.definirEsquemaVacunacion(request);
	}

	@GetMapping("/api/esquemas-vacunacion")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Listar los esquemas de vacunación configurados")
	@ApiResponse(responseCode = "200", description = "Esquemas de vacunación")
	public List<EsquemaVacunacionResponse> listarEsquemas(@RequestParam(required = false) String especie) {
		return historiaService.listarEsquemasVacunacion(especie);
	}

	@GetMapping("/api/vacunas/alertas")
	@PreAuthorize("hasAnyRole('RECEPCIONISTA','VETERINARIO','ADMINISTRADOR')")
	@Operation(summary = "Consultar vacunas próximas a vencer o vencidas (HU-038, RN-01)")
	@ApiResponse(responseCode = "200", description = "Alertas con el teléfono del propietario")
	public List<AlertaVacunaResponse> alertasVacunas(@RequestParam(defaultValue = "7") int dias) {
		return historiaService.consultarAlertasVacunas(dias);
	}

	@PostMapping("/api/hospitalizaciones")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('VETERINARIO','ADMINISTRADOR')")
	@Operation(summary = "Ordenar la hospitalización de una mascota con motivo y cubículo (HU-047)")
	@ApiResponse(responseCode = "201", description = "Hospitalización activa y cubículo ocupado")
	@ApiResponse(responseCode = "409", description = "Sin cubículos disponibles")
	public Hospitalizacion hospitalizar(@Valid @RequestBody HospitalizarRequest request) {
		return historiaService.hospitalizar(request);
	}

	@GetMapping("/api/hospitalizaciones")
	@PreAuthorize("hasAnyRole('VETERINARIO','AUXILIAR','RECEPCIONISTA','CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Listar hospitalizaciones filtrando por estado (ACTIVA o ALTA)")
	@ApiResponse(responseCode = "200", description = "Lista de hospitalizaciones")
	public List<Hospitalizacion> listarHospitalizaciones(
			@RequestParam(required = false) EstadoHospitalizacion estado) {
		return historiaService.listarHospitalizaciones(estado);
	}

	@PostMapping("/api/hospitalizaciones/{id}/evoluciones")
	@PreAuthorize("hasAnyRole('AUXILIAR','VETERINARIO','ADMINISTRADOR')")
	@Operation(summary = "Registrar evoluciones y medicamentos administrados durante la hospitalización (HU-048)")
	@ApiResponse(responseCode = "200", description = "Evolución registrada")
	public Hospitalizacion registrarEvolucion(
			@PathVariable String id,
			@Valid @RequestBody EvolucionHospitalizacionRequest request) {
		return historiaService.registrarEvolucion(id, request);
	}

	@PatchMapping("/api/hospitalizaciones/{id}/alta")
	@PreAuthorize("hasAnyRole('VETERINARIO','ADMINISTRADOR')")
	@Operation(summary = "Dar de alta hospitalaria (HU-049)")
	@ApiResponse(responseCode = "200", description = "Días calculados, cubículo libre y estancia pendiente de facturar")
	public Hospitalizacion darAlta(
			@PathVariable String id,
			@RequestBody(required = false) AltaHospitalariaRequest request) {
		return historiaService.darAltaHospitalaria(id, request);
	}
}

