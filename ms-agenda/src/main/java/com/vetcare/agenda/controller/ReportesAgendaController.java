package com.vetcare.agenda.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vetcare.agenda.dto.ResumenAgendaResponse;
import com.vetcare.agenda.service.AgendaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Indicadores de agenda para el tablero del administrador (HU-072).
 */
@RestController
@RequestMapping("/api/reportes")
@Tag(name = "Reportes de Agenda", description = "Indicadores de citas atendidas y ocupación de cupos (HU-072, HU-073)")
public class ReportesAgendaController {

	private final AgendaService agendaService;

	public ReportesAgendaController(AgendaService agendaService) {
		this.agendaService = agendaService;
	}

	@GetMapping("/resumen")
	@PreAuthorize("hasRole('ADMINISTRADOR')")
	@Operation(summary = "Resumen de citas y ocupación por veterinario en un rango de fechas (HU-072)")
	@ApiResponse(responseCode = "200", description = "Indicadores del período")
	public ResumenAgendaResponse resumen(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
		return agendaService.obtenerResumen(desde, hasta);
	}
}

