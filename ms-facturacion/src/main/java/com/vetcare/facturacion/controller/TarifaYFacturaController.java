package com.vetcare.facturacion.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.vetcare.facturacion.dto.FacturacionDtos.ActualizarTarifaRequest;
import com.vetcare.facturacion.dto.FacturacionDtos.AnularFacturaRequest;
import com.vetcare.facturacion.dto.FacturacionDtos.AplicarDescuentoRequest;
import com.vetcare.facturacion.dto.FacturacionDtos.FacturaResponse;
import com.vetcare.facturacion.dto.FacturacionDtos.GenerarFacturaRequest;
import com.vetcare.facturacion.dto.FacturacionDtos.RegistrarPagoRequest;
import com.vetcare.facturacion.dto.FacturacionDtos.TarifaResponse;
import com.vetcare.facturacion.model.EstadoFactura;
import com.vetcare.facturacion.model.Factura.ItemFactura;
import com.vetcare.facturacion.service.FacturacionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Endpoints de tarifas, facturación consolidada, descuentos, pagos, abonos y anulación (HU-061 a HU-068, HU-070).
 */
@RestController
@Tag(name = "Tarifas y Facturas", description = "Configuración de tarifas, facturación consolidada, descuentos, pagos mixtos y anulación")
public class TarifaYFacturaController {

	private final FacturacionService facturacionService;

	public TarifaYFacturaController(FacturacionService facturacionService) {
		this.facturacionService = facturacionService;
	}

	@GetMapping("/api/tarifas")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Listar las tarifas vigentes de los servicios")
	@ApiResponse(responseCode = "200", description = "Lista de tarifas")
	public List<TarifaResponse> listarTarifas() {
		return facturacionService.listarTarifas();
	}

	@PutMapping("/api/tarifas/{id}")
	@PreAuthorize("hasRole('ADMINISTRADOR')")
	@Operation(summary = "Configurar o actualizar la tarifa de un servicio (HU-062)")
	@ApiResponse(responseCode = "200", description = "Tarifa actualizada y cambio guardado en el historial")
	@ApiResponse(responseCode = "400", description = "Precio menor o igual a cero")
	public TarifaResponse actualizarTarifa(
			@PathVariable String id,
			@Valid @RequestBody ActualizarTarifaRequest request) {
		return facturacionService.actualizarTarifa(id, request);
	}

	@GetMapping("/api/facturas/pendientes-mascota/{mascotaId}")
	@PreAuthorize("hasAnyRole('CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Previsualizar los ítems pendientes de facturar de una mascota en todos los servicios")
	@ApiResponse(responseCode = "200", description = "Ítems consolidados pendientes de facturar")
	public List<ItemFactura> previsualizarPendientes(@PathVariable String mascotaId) {
		return facturacionService.previsualizarItemsPendientes(mascotaId);
	}

	@PostMapping("/api/facturas")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Generar la factura consolidada de una atención (HU-061)")
	@ApiResponse(responseCode = "201", description = "Factura generada e ítems marcados como facturados")
	@ApiResponse(responseCode = "422", description = "La mascota no tiene ítems pendientes de facturar")
	public FacturaResponse generarFactura(@Valid @RequestBody GenerarFacturaRequest request) {
		return facturacionService.generarFactura(request);
	}

	@GetMapping("/api/facturas")
	@PreAuthorize("hasAnyRole('CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Listar facturas filtrando por estado y mascota")
	@ApiResponse(responseCode = "200", description = "Lista de facturas")
	public List<FacturaResponse> listarFacturas(
			@RequestParam(required = false) EstadoFactura estado,
			@RequestParam(required = false) String mascotaId) {
		return facturacionService.listarFacturas(estado, mascotaId);
	}

	@GetMapping("/api/facturas/{id}")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Obtener una factura por su id")
	@ApiResponse(responseCode = "200", description = "Factura encontrada")
	@ApiResponse(responseCode = "404", description = "Factura no encontrada")
	public FacturaResponse obtenerFactura(@PathVariable String id) {
		return facturacionService.obtenerFactura(id);
	}

	@PatchMapping("/api/facturas/{id}/descuento")
	@PreAuthorize("hasAnyRole('CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Aplicar descuento a la factura (> 20 % exige rol ADMINISTRADOR) (HU-063)")
	@ApiResponse(responseCode = "200", description = "Totales recalculados con descuento e IVA")
	@ApiResponse(responseCode = "403", description = "Descuento mayor al 20 % sin rol ADMINISTRADOR")
	public FacturaResponse aplicarDescuento(
			@PathVariable String id,
			@Valid @RequestBody AplicarDescuentoRequest request) {
		return facturacionService.aplicarDescuento(id, request);
	}

	@PostMapping("/api/facturas/{id}/pagos")
	@PreAuthorize("hasAnyRole('CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Registrar pago en efectivo, tarjeta o transferencia (HU-064)")
	@ApiResponse(responseCode = "200", description = "Pago registrado; pasa a PAGADA cuando la suma iguala el total")
	@ApiResponse(responseCode = "400", description = "Pago supera el saldo pendiente")
	public FacturaResponse registrarPago(
			@PathVariable String id,
			@Valid @RequestBody RegistrarPagoRequest request) {
		return facturacionService.registrarPago(id, request);
	}

	@PostMapping("/api/facturas/{id}/abonos")
	@PreAuthorize("hasAnyRole('CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Registrar abono a una factura (el saldo nunca queda negativo) (HU-068)")
	@ApiResponse(responseCode = "200", description = "Abono registrado")
	@ApiResponse(responseCode = "400", description = "Abono mayor al saldo")
	public FacturaResponse registrarAbono(
			@PathVariable String id,
			@Valid @RequestBody RegistrarPagoRequest request) {
		return facturacionService.registrarPago(id, request);
	}

	@PatchMapping("/api/facturas/{id}/anular")
	@PreAuthorize("hasAnyRole('CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Anular una factura indicando el motivo; los ítems vuelven a pendientes (HU-065)")
	@ApiResponse(responseCode = "200", description = "Factura anulada e ítems liberados")
	@ApiResponse(responseCode = "400", description = "Motivo de anulación obligatorio")
	public FacturaResponse anularFactura(
			@PathVariable String id,
			@Valid @RequestBody AnularFacturaRequest request) {
		return facturacionService.anularFactura(id, request);
	}

	@PostMapping("/api/facturas/{id}/enviar")
	@PreAuthorize("hasAnyRole('CAJERO','ADMINISTRADOR')")
	@Operation(summary = "Enviar la factura por correo al propietario (HU-070)")
	@ApiResponse(responseCode = "200", description = "Factura enviada")
	public Map<String, String> enviarPorCorreo(@PathVariable String id) {
		return facturacionService.enviarFacturaPorCorreo(id);
	}

	@GetMapping("/api/portal/facturas")
	@PreAuthorize("hasAnyRole('PROPIETARIO','ADMINISTRADOR')")
	@Operation(summary = "Consultar mis facturas en el portal del propietario (HU-067)")
	@ApiResponse(responseCode = "200", description = "Facturas del propietario autenticado")
	public List<FacturaResponse> misFacturasPortal() {
		return facturacionService.listarMisFacturasPortal();
	}
}

