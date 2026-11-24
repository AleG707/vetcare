package com.vetcare.historia.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vetcare.historia.dto.DespachoFormulaRequest;
import com.vetcare.historia.dto.ResultadoLaboratorioRequest;
import com.vetcare.historia.dto.VigenciaFormulaResponse;
import com.vetcare.historia.model.EstadoOrdenLaboratorio;
import com.vetcare.historia.model.OrdenLaboratorio;
import com.vetcare.historia.service.HistoriaClinicaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Endpoints de órdenes de laboratorio y vigencia/despacho de fórmulas médicas (HU-042, HU-043, HU-046, RN-02).
 */
@RestController
@Tag(name = "Laboratorio y Fórmulas", description = "Órdenes de laboratorio pendientes, resultados y vigencia de fórmulas (RN-02)")
public class LaboratorioYFormulasController {

	private final HistoriaClinicaService historiaService;

	public LaboratorioYFormulasController(HistoriaClinicaService historiaService) {
		this.historiaService = historiaService;
	}

	@GetMapping("/api/ordenes-laboratorio")
	@PreAuthorize("hasAnyRole('LABORATORIO','VETERINARIO','ADMINISTRADOR')")
	@Operation(summary = "Consultar órdenes de laboratorio (urgentes primero) (HU-042)")
	@ApiResponse(responseCode = "200", description = "Lista ordenada por prioridad y fecha")
	public List<OrdenLaboratorio> listarOrdenes(
			@RequestParam(required = false) EstadoOrdenLaboratorio estado) {
		return historiaService.listarOrdenesLaboratorio(estado);
	}

	@PutMapping("/api/ordenes-laboratorio/{id}/resultado")
	@PreAuthorize("hasAnyRole('LABORATORIO','ADMINISTRADOR')")
	@Operation(summary = "Registrar los resultados de un examen de laboratorio (HU-043)")
	@ApiResponse(responseCode = "200", description = "Orden completada con fecha y responsable")
	@ApiResponse(responseCode = "409", description = "La orden ya estaba completada")
	public OrdenLaboratorio registrarResultado(
			@PathVariable String id,
			@Valid @RequestBody ResultadoLaboratorioRequest request) {
		return historiaService.registrarResultadoLaboratorio(id, request);
	}

	@GetMapping("/api/formulas")
	@PreAuthorize("hasAnyRole('FARMACIA','VETERINARIO','ADMINISTRADOR')")
	@Operation(summary = "Listar las fórmulas médicas emitidas con su estado de vigencia")
	@ApiResponse(responseCode = "200", description = "Lista de fórmulas")
	public List<VigenciaFormulaResponse> listarFormulas() {
		return historiaService.listarFormulas();
	}

	@GetMapping("/api/formulas/{id}/vigencia")
	@PreAuthorize("hasAnyRole('FARMACIA','VETERINARIO','CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Consultar si una fórmula está vigente y sus cantidades pendientes (HU-046, RN-02)")
	@ApiResponse(responseCode = "200", description = "Estado de vigencia y cantidades pendientes")
	@ApiResponse(responseCode = "404", description = "Fórmula no encontrada")
	public VigenciaFormulaResponse consultarVigencia(@PathVariable String id) {
		return historiaService.consultarVigenciaFormula(id);
	}

	@PatchMapping("/api/formulas/{id}/despacho")
	@PreAuthorize("hasAnyRole('FARMACIA','ADMINISTRADOR')")
	@Operation(summary = "Descontar las cantidades despachadas de una fórmula (usado por ms-farmacia, RN-02)")
	@ApiResponse(responseCode = "200", description = "Cantidades actualizadas")
	@ApiResponse(responseCode = "422", description = "Fórmula no vigente o cantidad mayor a la pendiente")
	public VigenciaFormulaResponse registrarDespacho(
			@PathVariable String id,
			@Valid @RequestBody DespachoFormulaRequest request) {
		return historiaService.registrarDespachoFormula(id, request);
	}
}

