package com.vetcare.historia.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vetcare.historia.dto.DocumentosPortalResponse;
import com.vetcare.historia.dto.ResumenHistoriaResponse;
import com.vetcare.historia.model.VacunaAplicada;
import com.vetcare.historia.service.HistoriaClinicaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Endpoints del portal del propietario y reportes en ms-historia-clinica (HU-039, HU-050, HU-072).
 */
@RestController
@Tag(name = "Portal y Reportes Clínicos", description = "Carné de vacunación, documentos publicados y resumen clínico")
public class PortalYReportesHistoriaController {

	private final HistoriaClinicaService historiaService;

	public PortalYReportesHistoriaController(HistoriaClinicaService historiaService) {
		this.historiaService = historiaService;
	}

	@GetMapping("/api/portal/mascotas/{id}/vacunas")
	@PreAuthorize("hasAnyRole('PROPIETARIO','ADMINISTRADOR')")
	@Operation(summary = "Consultar el carné de vacunación de mi mascota (HU-039)")
	@ApiResponse(responseCode = "200", description = "Vacunas aplicadas y próximas dosis")
	@ApiResponse(responseCode = "403", description = "Mascota ajena")
	public List<VacunaAplicada> vacunasPortal(@PathVariable String id) {
		return historiaService.obtenerVacunasPortal(id);
	}

	@GetMapping("/api/portal/mascotas/{id}/documentos")
	@PreAuthorize("hasAnyRole('PROPIETARIO','ADMINISTRADOR')")
	@Operation(summary = "Consultar resultados de laboratorio y fórmulas de mi mascota (HU-050)")
	@ApiResponse(responseCode = "200", description = "Fórmulas y resultados publicados")
	@ApiResponse(responseCode = "403", description = "Mascota ajena")
	public DocumentosPortalResponse documentosPortal(@PathVariable String id) {
		return historiaService.obtenerDocumentosPortal(id);
	}

	@GetMapping("/api/reportes/resumen")
	@PreAuthorize("hasRole('ADMINISTRADOR')")
	@Operation(summary = "Resumen de consultas y hospitalizaciones activas para el tablero (HU-072)")
	@ApiResponse(responseCode = "200", description = "Indicadores clínicos")
	public ResumenHistoriaResponse resumen(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
		return historiaService.obtenerResumen(desde, hasta);
	}
}

