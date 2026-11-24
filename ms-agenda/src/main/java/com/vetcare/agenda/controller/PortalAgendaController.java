package com.vetcare.agenda.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.vetcare.agenda.dto.AgendarCitaRequest;
import com.vetcare.agenda.dto.CitaResponse;
import com.vetcare.agenda.service.AgendaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Portal del propietario en ms-agenda (HU-024).
 */
@RestController
@RequestMapping("/api/portal/citas")
@Tag(name = "Portal del Propietario - Citas", description = "Solicitud y consulta de citas del propietario (HU-024)")
public class PortalAgendaController {

	private final AgendaService agendaService;

	public PortalAgendaController(AgendaService agendaService) {
		this.agendaService = agendaService;
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('PROPIETARIO','ADMINISTRADOR')")
	@Operation(summary = "Consultar las citas de mis mascotas")
	@ApiResponse(responseCode = "200", description = "Citas del propietario autenticado")
	public List<CitaResponse> misCitas() {
		return agendaService.listarMisCitasPortal();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('PROPIETARIO','ADMINISTRADOR')")
	@Operation(summary = "Solicitar una cita desde el portal (HU-024)",
			description = "Solo para mascotas del propietario autenticado; queda PENDIENTE_CONFIRMACION y reserva el cupo.")
	@ApiResponse(responseCode = "201", description = "Cita solicitada en estado PENDIENTE_CONFIRMACION")
	@ApiResponse(responseCode = "403", description = "Mascota ajena")
	@ApiResponse(responseCode = "409", description = "Sin cupos o franja ocupada")
	public CitaResponse solicitar(@Valid @RequestBody AgendarCitaRequest request) {
		return agendaService.agendarCita(request, true);
	}
}

