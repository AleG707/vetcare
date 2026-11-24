package com.vetcare.agenda.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vetcare.agenda.dto.DisponibilidadVeterinarioResponse;
import com.vetcare.agenda.dto.HorarioVeterinarioRequest;
import com.vetcare.agenda.dto.HorarioVeterinarioResponse;
import com.vetcare.agenda.dto.ResumenAgendaResponse;
import com.vetcare.agenda.service.AgendaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Configuración de horarios, disponibilidad y ocupación (HU-021, HU-023, HU-073).
 */
@RestController
@RequestMapping("/api/agenda")
@Tag(name = "Agenda y Disponibilidad", description = "Configuración de horarios, cupos diarios y disponibilidad (HU-021, HU-023, HU-073)")
public class AgendaController {

	private final AgendaService agendaService;

	public AgendaController(AgendaService agendaService) {
		this.agendaService = agendaService;
	}

	@PostMapping("/veterinarios/{id}/horario")
	@PreAuthorize("hasAnyRole('ADMINISTRADOR','PELUQUERIA')")
	@Operation(summary = "Configurar el horario y el número de cupos diarios de un veterinario o peluquería (HU-021)")
	@ApiResponse(responseCode = "200", description = "Horario configurado y franjas generadas")
	@ApiResponse(responseCode = "400", description = "Cupos inválidos o rango de horas inválido")
	public HorarioVeterinarioResponse configurarHorario(
			@PathVariable String id,
			@Valid @RequestBody HorarioVeterinarioRequest request) {
		return agendaService.configurarHorario(id, request);
	}

	@GetMapping("/horarios")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Listar los horarios configurados de veterinarios y peluquería")
	@ApiResponse(responseCode = "200", description = "Lista de horarios")
	public List<HorarioVeterinarioResponse> listarHorarios() {
		return agendaService.listarHorarios();
	}

	@GetMapping("/disponibilidad")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Consultar la disponibilidad de los veterinarios por fecha (HU-023)")
	@ApiResponse(responseCode = "200", description = "Franjas libres y cupos restantes")
	public List<DisponibilidadVeterinarioResponse> disponibilidad(
			@RequestParam(required = false) String veterinarioId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
		return agendaService.consultarDisponibilidad(veterinarioId, fecha);
	}

	@GetMapping("/reportes/ocupacion")
	@PreAuthorize("hasRole('ADMINISTRADOR')")
	@Operation(summary = "Consultar la ocupación de cupos por veterinario (HU-073)")
	@ApiResponse(responseCode = "200", description = "Porcentaje de cupos usados por veterinario")
	public ResumenAgendaResponse ocupacion(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
		LocalDate inicio = desde != null ? desde : (fecha != null ? fecha : LocalDate.now());
		LocalDate fin = hasta != null ? hasta : inicio;
		return agendaService.obtenerResumen(inicio, fin);
	}
}

