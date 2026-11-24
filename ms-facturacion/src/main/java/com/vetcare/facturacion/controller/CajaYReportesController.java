package com.vetcare.facturacion.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.vetcare.facturacion.dto.FacturacionDtos.AperturaCajaRequest;
import com.vetcare.facturacion.dto.FacturacionDtos.CajaResponse;
import com.vetcare.facturacion.dto.FacturacionDtos.CierreCajaRequest;
import com.vetcare.facturacion.dto.FacturacionDtos.ResumenFacturacionResponse;
import com.vetcare.facturacion.dto.FacturacionDtos.TableroAdminResponse;
import com.vetcare.facturacion.service.FacturacionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Endpoints de apertura/cierre de caja y reportes financieros / tablero administrativo (HU-066, HU-069, HU-072).
 */
@RestController
@Tag(name = "Caja y Reportes Financieros", description = "Apertura y cierre de caja, reporte de ingresos y tablero del administrador")
public class CajaYReportesController {

	private final FacturacionService facturacionService;

	public CajaYReportesController(FacturacionService facturacionService) {
		this.facturacionService = facturacionService;
	}

	@PostMapping("/api/cajas/apertura")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Abrir la caja del turno con monto inicial (HU-066)")
	@ApiResponse(responseCode = "201", description = "Caja abierta")
	@ApiResponse(responseCode = "409", description = "Ya existe una caja abierta")
	public CajaResponse abrirCaja(@Valid @RequestBody AperturaCajaRequest request) {
		return facturacionService.abrirCaja(request);
	}

	@PostMapping("/api/cajas/cierre")
	@PreAuthorize("hasAnyRole('CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Cerrar la caja del turno registrando el monto contado y la diferencia (HU-066)")
	@ApiResponse(responseCode = "200", description = "Caja cerrada con diferencia calculada")
	@ApiResponse(responseCode = "409", description = "No hay caja abierta")
	public CajaResponse cerrarCaja(@Valid @RequestBody CierreCajaRequest request) {
		return facturacionService.cerrarCaja(request);
	}

	@GetMapping("/api/cajas")
	@PreAuthorize("hasAnyRole('CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Listar los turnos de caja")
	@ApiResponse(responseCode = "200", description = "Turnos de caja")
	public List<CajaResponse> listarCajas() {
		return facturacionService.listarCajas();
	}

	@GetMapping("/api/facturas/reportes/ingresos")
	@PreAuthorize("hasRole('ADMINISTRADOR')")
	@Operation(summary = "Consultar ingresos por período, servicio y medio de pago (HU-069)")
	@ApiResponse(responseCode = "200", description = "Totales por servicio y medio de pago")
	public ResumenFacturacionResponse reporteIngresos(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
		return facturacionService.obtenerResumen(desde, hasta);
	}

	@GetMapping("/api/reportes/resumen")
	@PreAuthorize("hasRole('ADMINISTRADOR')")
	@Operation(summary = "Resumen financiero para el tablero del administrador (HU-072)")
	@ApiResponse(responseCode = "200", description = "Indicadores de facturación")
	public ResumenFacturacionResponse resumen(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
		return facturacionService.obtenerResumen(desde, hasta);
	}

	@GetMapping("/api/reportes/tablero")
	@PreAuthorize("hasRole('ADMINISTRADOR')")
	@Operation(summary = "Tablero consolidado con citas atendidas, ocupación, ventas de farmacia e ingresos (HU-072)")
	@ApiResponse(responseCode = "200", description = "Tablero de indicadores de toda la clínica")
	public TableroAdminResponse tablero(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
		return facturacionService.obtenerTablero(desde, hasta);
	}
}

