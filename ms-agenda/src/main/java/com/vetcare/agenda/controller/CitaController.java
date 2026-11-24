package com.vetcare.agenda.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.vetcare.agenda.dto.AgendarCitaRequest;
import com.vetcare.agenda.dto.CambiarEstadoCitaRequest;
import com.vetcare.agenda.dto.CitaResponse;
import com.vetcare.agenda.dto.FinalizarPeluqueriaRequest;
import com.vetcare.agenda.dto.MarcarFacturadoRequest;
import com.vetcare.agenda.dto.ReprogramarOCancelarCitaRequest;
import com.vetcare.agenda.model.TipoCita;
import com.vetcare.agenda.service.AgendaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Gestión de citas médicas y servicios de peluquería (HU-022, HU-025 a HU-029, RN-03).
 */
@RestController
@RequestMapping("/api/citas")
@Tag(name = "Citas y Peluquería", description = "Agendamiento, reprogramación, cancelación, llegada y peluquería (HU-022 a HU-029)")
public class CitaController {

	private final AgendaService agendaService;

	public CitaController(AgendaService agendaService) {
		this.agendaService = agendaService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('RECEPCIONISTA','PELUQUERIA','ADMINISTRADOR')")
	@Operation(summary = "Agendar una cita indicando mascota, veterinario, fecha, hora y motivo (HU-022)")
	@ApiResponse(responseCode = "201", description = "Cita confirmada y cupo descontado")
	@ApiResponse(responseCode = "400", description = "Datos inválidos")
	@ApiResponse(responseCode = "404", description = "Mascota o veterinario no encontrado")
	@ApiResponse(responseCode = "409", description = "Sin cupos disponibles, franja no disponible o mascota inactiva")
	@ApiResponse(responseCode = "422", description = "Fuera del horario configurado")
	public CitaResponse agendar(@Valid @RequestBody AgendarCitaRequest request) {
		return agendaService.agendarCita(request, false);
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('RECEPCIONISTA','VETERINARIO','AUXILIAR','PELUQUERIA','CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Ver citas filtrando por veterinario, fecha, tipo o mascota (HU-027)")
	@ApiResponse(responseCode = "200", description = "Lista de citas ordenadas por hora")
	public List<CitaResponse> listar(
			@RequestParam(required = false) String veterinarioId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
			@RequestParam(required = false) TipoCita tipo,
			@RequestParam(required = false) String mascotaId) {
		return agendaService.listarCitas(veterinarioId, fecha, tipo, mascotaId);
	}

	@GetMapping("/{id}")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Obtener una cita por su id")
	@ApiResponse(responseCode = "200", description = "Cita encontrada")
	@ApiResponse(responseCode = "404", description = "Cita no encontrada")
	public CitaResponse obtener(@PathVariable String id) {
		return agendaService.obtenerPorId(id);
	}

	@PatchMapping("/{id}")
	@PreAuthorize("hasAnyRole('RECEPCIONISTA','PELUQUERIA','ADMINISTRADOR')")
	@Operation(summary = "Reprogramar o cancelar una cita (HU-025)")
	@ApiResponse(responseCode = "200", description = "Cita reprogramada o cancelada")
	@ApiResponse(responseCode = "400", description = "Cancelación sin motivo")
	@ApiResponse(responseCode = "409", description = "Nueva franja ocupada o sin cupos")
	public CitaResponse reprogramarOCancelar(
			@PathVariable String id,
			@RequestBody ReprogramarOCancelarCitaRequest request) {
		return agendaService.reprogramarOCancelar(id, request);
	}

	@PatchMapping("/{id}/llegada")
	@PreAuthorize("hasAnyRole('RECEPCIONISTA','PELUQUERIA','ADMINISTRADOR')")
	@Operation(summary = "Registrar la llegada del paciente - check-in (HU-026)")
	@ApiResponse(responseCode = "200", description = "Cita en estado EN_ESPERA con hora de llegada")
	public CitaResponse registrarLlegada(@PathVariable String id) {
		return agendaService.registrarLlegada(id);
	}

	@PatchMapping("/{id}/estado")
	@PreAuthorize("hasAnyRole('RECEPCIONISTA','VETERINARIO','AUXILIAR','PELUQUERIA','ADMINISTRADOR')")
	@Operation(summary = "Cambiar el estado de una cita (usado por ms-historia-clinica y recepción)")
	@ApiResponse(responseCode = "200", description = "Estado de la cita actualizado")
	public CitaResponse cambiarEstado(
			@PathVariable String id,
			@Valid @RequestBody CambiarEstadoCitaRequest request) {
		return agendaService.cambiarEstado(id, request);
	}

	@PostMapping("/peluqueria")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('PELUQUERIA','RECEPCIONISTA','ADMINISTRADOR')")
	@Operation(summary = "Agendar servicio de baño y estética con cupos propios (HU-028)")
	@ApiResponse(responseCode = "201", description = "Servicio de peluquería agendado")
	@ApiResponse(responseCode = "409", description = "Sin cupos de peluquería o franja ocupada")
	public CitaResponse agendarPeluqueria(@Valid @RequestBody AgendarCitaRequest request) {
		AgendarCitaRequest reqPeluqueria = new AgendarCitaRequest(
				request.mascotaId(),
				request.veterinarioId() != null && !request.veterinarioId().isBlank()
						? request.veterinarioId()
						: AgendaService.ID_PELUQUERIA,
				request.fecha(),
				request.hora(),
				request.motivo(),
				TipoCita.PELUQUERIA);
		return agendaService.agendarCita(reqPeluqueria, false);
	}

	@PatchMapping("/peluqueria/{id}/finalizar")
	@PreAuthorize("hasAnyRole('PELUQUERIA','ADMINISTRADOR')")
	@Operation(summary = "Registrar el servicio de peluquería realizado con observaciones (HU-029)")
	@ApiResponse(responseCode = "200", description = "Servicio en estado PENDIENTE_FACTURAR")
	public CitaResponse finalizarPeluqueria(
			@PathVariable String id,
			@Valid @RequestBody FinalizarPeluqueriaRequest request) {
		return agendaService.finalizarPeluqueria(id, request);
	}

	@GetMapping("/pendientes-facturar")
	@PreAuthorize("hasAnyRole('CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Consultar servicios de peluquería pendientes de facturar de una mascota")
	@ApiResponse(responseCode = "200", description = "Servicios de peluquería pendientes de facturar")
	public List<CitaResponse> pendientesFacturar(@RequestParam String mascotaId) {
		return agendaService.listarPendientesFacturar(mascotaId);
	}

	@PatchMapping("/{id}/facturado")
	@PreAuthorize("hasAnyRole('CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Marcar o desmarcar un servicio de peluquería como facturado")
	@ApiResponse(responseCode = "200", description = "Estado de facturación actualizado")
	public CitaResponse marcarFacturado(
			@PathVariable String id,
			@RequestBody(required = false) MarcarFacturadoRequest request) {
		return agendaService.marcarFacturado(id, request);
	}
}

