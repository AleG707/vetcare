package com.vetcare.farmacia.controller;

import java.util.List;
import java.util.Map;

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

import com.vetcare.farmacia.dto.DespacharFormulaRequest;
import com.vetcare.farmacia.dto.DespachoResponse;
import com.vetcare.farmacia.service.FarmaciaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Endpoints de despachos de fórmulas médicas (HU-053, RN-02, RN-04).
 */
@RestController
@RequestMapping("/api/despachos")
@Tag(name = "Despachos de Farmacia", description = "Despacho de medicamentos con validación de fórmula vigente (RN-02) y FEFO (RN-04)")
public class DespachoController {

	private final FarmaciaService farmaciaService;

	public DespachoController(FarmaciaService farmaciaService) {
		this.farmaciaService = farmaciaService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('FARMACIA','ADMINISTRADOR')")
	@Operation(summary = "Despachar los medicamentos de una fórmula médica vigente (HU-053, RN-02, RN-04)")
	@ApiResponse(responseCode = "201", description = "Despacho realizado descontando primero del lote que vence antes (FEFO)")
	@ApiResponse(responseCode = "409", description = "Stock insuficiente (no modifica el inventario)")
	@ApiResponse(responseCode = "422", description = "No se puede despachar sin fórmula vigente o cantidad mayor a la pendiente")
	public DespachoResponse despachar(@Valid @RequestBody DespacharFormulaRequest request) {
		return farmaciaService.despachar(request);
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('FARMACIA','CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Listar los despachos realizados")
	@ApiResponse(responseCode = "200", description = "Lista de despachos")
	public List<DespachoResponse> listar() {
		return farmaciaService.listarDespachos();
	}

	@GetMapping("/pendientes-facturar")
	@PreAuthorize("hasAnyRole('CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Consultar despachos pendientes de facturar de una mascota")
	@ApiResponse(responseCode = "200", description = "Despachos no facturados de la mascota")
	public List<DespachoResponse> pendientesFacturar(@RequestParam String mascotaId) {
		return farmaciaService.listarDespachosPendientesFacturar(mascotaId);
	}

	@PatchMapping("/{id}/facturado")
	@PreAuthorize("hasAnyRole('CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Marcar o desmarcar un despacho como facturado")
	@ApiResponse(responseCode = "200", description = "Estado de facturación actualizado")
	public DespachoResponse marcarFacturado(
			@PathVariable String id,
			@RequestBody(required = false) Map<String, Boolean> body) {
		Boolean facturado = body != null && body.containsKey("facturado") ? body.get("facturado") : Boolean.TRUE;
		return farmaciaService.marcarDespachoFacturado(id, facturado);
	}
}

