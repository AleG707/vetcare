package com.vetcare.historia.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import org.springframework.web.multipart.MultipartFile;

import com.vetcare.historia.dto.AplicarVacunaRequest;
import com.vetcare.historia.dto.HistoriaClinicaResponse;
import com.vetcare.historia.dto.ItemPendienteFacturarHistoria;
import com.vetcare.historia.dto.MarcarItemFacturadoRequest;
import com.vetcare.historia.model.AdjuntoClinico;
import com.vetcare.historia.model.OrdenLaboratorio;
import com.vetcare.historia.model.VacunaAplicada;
import com.vetcare.historia.service.HistoriaClinicaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Endpoints del documento de historia clínica por mascota (HU-034, HU-037, HU-040, HU-044).
 */
@RestController
@RequestMapping("/api/historias")
@Tag(name = "Historias Clínicas", description = "Consulta de historia clínica única por mascota, vacunas, adjuntos e ítems facturables")
public class HistoriaClinicaController {

	private final HistoriaClinicaService historiaService;

	public HistoriaClinicaController(HistoriaClinicaService historiaService) {
		this.historiaService = historiaService;
	}

	@GetMapping("/{mascotaId}")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Consultar la historia clínica completa de una mascota (HU-034)")
	@ApiResponse(responseCode = "200", description = "Historia clínica ordenada cronológicamente")
	public HistoriaClinicaResponse obtener(@PathVariable String mascotaId) {
		return historiaService.obtenerHistoria(mascotaId);
	}

	@PostMapping("/{mascotaId}/vacunas")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('VETERINARIO','ADMINISTRADOR')")
	@Operation(summary = "Registrar la vacuna aplicada con lote y fecha (HU-037, RN-01)")
	@ApiResponse(responseCode = "201", description = "Vacuna registrada con próxima dosis calculada")
	@ApiResponse(responseCode = "400", description = "Vacuna fuera del esquema de la especie")
	public VacunaAplicada registrarVacuna(
			@PathVariable String mascotaId,
			@Valid @RequestBody AplicarVacunaRequest request) {
		return historiaService.registrarVacuna(mascotaId, request);
	}

	@GetMapping("/{mascotaId}/laboratorio")
	@PreAuthorize("hasAnyRole('VETERINARIO','LABORATORIO','AUXILIAR','ADMINISTRADOR')")
	@Operation(summary = "Ver resultados de laboratorio en la historia clínica (HU-044)")
	@ApiResponse(responseCode = "200", description = "Órdenes y resultados de laboratorio de la mascota")
	public List<OrdenLaboratorio> listarLaboratorio(@PathVariable String mascotaId) {
		return historiaService.listarLaboratorioPorMascota(mascotaId);
	}

	@PostMapping(value = "/{mascotaId}/adjuntos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('VETERINARIO','LABORATORIO','ADMINISTRADOR')")
	@Operation(summary = "Adjuntar archivo (PDF, JPG o PNG <= 5 MB) a la historia clínica (HU-040)")
	@ApiResponse(responseCode = "201", description = "Archivo adjuntado")
	@ApiResponse(responseCode = "400", description = "Formato de archivo inválido")
	@ApiResponse(responseCode = "413", description = "Archivo supera 5 MB")
	public AdjuntoClinico adjuntar(
			@PathVariable String mascotaId,
			@RequestParam(required = false) String consultaId,
			@RequestParam(required = false) String descripcion,
			@RequestParam("archivo") MultipartFile archivo) {
		return historiaService.adjuntarArchivo(mascotaId, consultaId, descripcion, archivo);
	}

	@GetMapping("/{mascotaId}/pendientes-facturar")
	@PreAuthorize("hasAnyRole('CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Consultar ítems clínicos pendientes de facturar de una mascota (consultas, exámenes y hospitalización)")
	@ApiResponse(responseCode = "200", description = "Ítems clínicos pendientes de facturar")
	public List<ItemPendienteFacturarHistoria> pendientesFacturar(@PathVariable String mascotaId) {
		return historiaService.listarPendientesFacturar(mascotaId);
	}

	@PatchMapping("/items/{id}/facturado")
	@PreAuthorize("hasAnyRole('CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Marcar o desmarcar un ítem clínico como facturado")
	@ApiResponse(responseCode = "200", description = "Ítem actualizado")
	public Map<String, Object> marcarFacturado(
			@PathVariable String id,
			@RequestBody(required = false) MarcarItemFacturadoRequest request) {
		historiaService.marcarItemFacturado(id, request);
		return Map.of("id", id, "facturado", request == null || request.valorEfectivo());
	}
}

