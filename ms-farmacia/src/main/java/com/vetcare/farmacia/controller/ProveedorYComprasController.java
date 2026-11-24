package com.vetcare.farmacia.controller;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.vetcare.farmacia.dto.OrdenCompraDtos.ConfirmarOrdenCompraRequest;
import com.vetcare.farmacia.dto.OrdenCompraDtos.CrearOrdenCompraRequest;
import com.vetcare.farmacia.dto.OrdenCompraDtos.OrdenCompraResponse;
import com.vetcare.farmacia.dto.OrdenCompraDtos.RecepcionOrdenCompraRequest;
import com.vetcare.farmacia.dto.ProveedorRequest;
import com.vetcare.farmacia.dto.ProveedorResponse;
import com.vetcare.farmacia.dto.ResumenFarmaciaResponse;
import com.vetcare.farmacia.service.FarmaciaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Endpoints de proveedores, órdenes de compra, portal del proveedor y reportes de farmacia (HU-057 a HU-060, HU-072).
 */
@RestController
@Tag(name = "Proveedores y Órdenes de Compra", description = "Gestión de proveedores, órdenes de compra sugeridas y recepción de mercancía")
public class ProveedorYComprasController {

	private final FarmaciaService farmaciaService;

	public ProveedorYComprasController(FarmaciaService farmaciaService) {
		this.farmaciaService = farmaciaService;
	}

	@PostMapping("/api/proveedores")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('FARMACIA','ADMINISTRADOR')")
	@Operation(summary = "Registrar un proveedor de medicamentos e insumos (HU-057)")
	@ApiResponse(responseCode = "201", description = "Proveedor registrado")
	@ApiResponse(responseCode = "409", description = "NIT duplicado")
	public ProveedorResponse registrarProveedor(@Valid @RequestBody ProveedorRequest request) {
		return farmaciaService.registrarProveedor(request);
	}

	@GetMapping("/api/proveedores")
	@PreAuthorize("hasAnyRole('FARMACIA','PROVEEDOR','ADMINISTRADOR')")
	@Operation(summary = "Listar los proveedores registrados")
	@ApiResponse(responseCode = "200", description = "Lista de proveedores")
	public List<ProveedorResponse> listarProveedores() {
		return farmaciaService.listarProveedores();
	}

	@PostMapping("/api/ordenes-compra")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('FARMACIA','ADMINISTRADOR')")
	@Operation(summary = "Generar una orden de compra a un proveedor (HU-058, RN-04)",
			description = "Si no se envían ítems, sugiere automáticamente los medicamentos que están en o bajo el mínimo.")
	@ApiResponse(responseCode = "201", description = "Orden de compra creada en estado ENVIADA")
	public OrdenCompraResponse crearOrdenCompra(@Valid @RequestBody CrearOrdenCompraRequest request) {
		return farmaciaService.crearOrdenCompra(request);
	}

	@GetMapping("/api/ordenes-compra")
	@PreAuthorize("hasAnyRole('FARMACIA','ADMINISTRADOR')")
	@Operation(summary = "Listar todas las órdenes de compra")
	@ApiResponse(responseCode = "200", description = "Lista de órdenes de compra")
	public List<OrdenCompraResponse> listarOrdenesCompra() {
		return farmaciaService.listarOrdenesCompra();
	}

	@GetMapping("/api/proveedores/me/ordenes")
	@PreAuthorize("hasAnyRole('PROVEEDOR','ADMINISTRADOR')")
	@Operation(summary = "Consultar las órdenes de compra asignadas al proveedor autenticado (HU-059)")
	@ApiResponse(responseCode = "200", description = "Órdenes de compra del proveedor")
	public List<OrdenCompraResponse> misOrdenesProveedor() {
		return farmaciaService.listarMisOrdenesProveedor();
	}

	@PatchMapping("/api/proveedores/me/ordenes/{id}/confirmar")
	@PreAuthorize("hasAnyRole('PROVEEDOR','ADMINISTRADOR')")
	@Operation(summary = "Confirmar una orden de compra indicando la fecha estimada de entrega (HU-059)")
	@ApiResponse(responseCode = "200", description = "Orden en estado CONFIRMADA")
	@ApiResponse(responseCode = "403", description = "Orden pertenece a otro proveedor")
	public OrdenCompraResponse confirmarOrden(
			@PathVariable String id,
			@Valid @RequestBody ConfirmarOrdenCompraRequest request) {
		return farmaciaService.confirmarOrdenProveedor(id, request);
	}

	@PostMapping("/api/ordenes-compra/{id}/recepcion")
	@PreAuthorize("hasAnyRole('FARMACIA','ADMINISTRADOR')")
	@Operation(summary = "Registrar la recepción de mercancía de una orden de compra (HU-060, RN-04)")
	@ApiResponse(responseCode = "200", description = "Stock ingresado por lote y orden en estado RECIBIDA")
	public OrdenCompraResponse recepcion(
			@PathVariable String id,
			@Valid @RequestBody RecepcionOrdenCompraRequest request) {
		return farmaciaService.registrarRecepcionOrden(id, request);
	}

	@GetMapping("/api/reportes/resumen")
	@PreAuthorize("hasRole('ADMINISTRADOR')")
	@Operation(summary = "Indicadores de despachos y alertas de stock para el tablero del administrador (HU-072)")
	@ApiResponse(responseCode = "200", description = "Resumen de farmacia")
	public ResumenFarmaciaResponse resumen(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
		return farmaciaService.obtenerResumen(desde, hasta);
	}
}

