package com.vetcare.farmacia.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.vetcare.farmacia.dto.LoteRequest;
import com.vetcare.farmacia.dto.LoteResponse;
import com.vetcare.farmacia.dto.MedicamentoRequest;
import com.vetcare.farmacia.dto.MedicamentoResponse;
import com.vetcare.farmacia.dto.MovimientoKardexResponse;
import com.vetcare.farmacia.service.FarmaciaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Endpoints de medicamentos, lotes, kardex y alertas de inventario (HU-051, HU-052, HU-054, HU-055, HU-056, RN-04).
 */
@RestController
@Tag(name = "Medicamentos e Inventario", description = "Catálogo de farmacia, lotes con vencimiento, kardex y alertas (RN-04)")
public class MedicamentoController {

	private final FarmaciaService farmaciaService;

	public MedicamentoController(FarmaciaService farmaciaService) {
		this.farmaciaService = farmaciaService;
	}

	@PostMapping("/api/medicamentos")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('FARMACIA','ADMINISTRADOR')")
	@Operation(summary = "Registrar medicamento o insumo con código, presentación, precio y stock mínimo (HU-051)")
	@ApiResponse(responseCode = "201", description = "Medicamento registrado en el catálogo")
	@ApiResponse(responseCode = "409", description = "Código de medicamento duplicado")
	public MedicamentoResponse registrar(@Valid @RequestBody MedicamentoRequest request) {
		return farmaciaService.registrarMedicamento(request);
	}

	@GetMapping("/api/medicamentos")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Listar el catálogo de medicamentos con stock total y lotes")
	@ApiResponse(responseCode = "200", description = "Catálogo de medicamentos")
	public List<MedicamentoResponse> listar() {
		return farmaciaService.listarMedicamentos();
	}

	@GetMapping("/api/medicamentos/alertas-stock")
	@PreAuthorize("hasAnyRole('FARMACIA','ADMINISTRADOR')")
	@Operation(summary = "Recibir alertas de medicamentos con stock menor o igual al mínimo (HU-054, RN-04)")
	@ApiResponse(responseCode = "200", description = "Medicamentos en alerta de stock mínimo")
	public List<MedicamentoResponse> alertasStock() {
		return farmaciaService.listarAlertasStock();
	}

	@GetMapping("/api/medicamentos/{id}")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Obtener un medicamento por su id o código")
	@ApiResponse(responseCode = "200", description = "Medicamento encontrado")
	@ApiResponse(responseCode = "404", description = "Medicamento no encontrado")
	public MedicamentoResponse obtener(@PathVariable String id) {
		return farmaciaService.obtenerMedicamento(id);
	}

	@PostMapping("/api/medicamentos/{id}/lotes")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('FARMACIA','ADMINISTRADOR')")
	@Operation(summary = "Registrar un lote con fecha de vencimiento (HU-052, RN-04)")
	@ApiResponse(responseCode = "201", description = "Lote registrado y stock actualizado")
	@ApiResponse(responseCode = "400", description = "Lote vencido")
	public LoteResponse registrarLote(@PathVariable String id, @Valid @RequestBody LoteRequest request) {
		return farmaciaService.registrarLote(id, request);
	}

	@GetMapping("/api/medicamentos/{id}/kardex")
	@PreAuthorize("hasAnyRole('FARMACIA','ADMINISTRADOR')")
	@Operation(summary = "Consultar el kardex de un medicamento (HU-055, RN-04)")
	@ApiResponse(responseCode = "200", description = "Movimientos con saldo resultante")
	public List<MovimientoKardexResponse> kardex(@PathVariable String id) {
		return farmaciaService.consultarKardex(id);
	}

	@GetMapping("/api/lotes/por-vencer")
	@PreAuthorize("hasAnyRole('FARMACIA','ADMINISTRADOR')")
	@Operation(summary = "Consultar los lotes próximos a vencer (HU-056, RN-04)")
	@ApiResponse(responseCode = "200", description = "Lotes que vencen en los próximos N días")
	public List<LoteResponse> lotesPorVencer(@RequestParam(defaultValue = "30") int dias) {
		return farmaciaService.listarLotesPorVencer(dias);
	}
}

