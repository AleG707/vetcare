package com.vetcare.facturacion.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.vetcare.facturacion.model.Caja;
import com.vetcare.facturacion.model.EstadoFactura;
import com.vetcare.facturacion.model.Factura;
import com.vetcare.facturacion.model.Factura.ItemFactura;
import com.vetcare.facturacion.model.Factura.PagoFactura;
import com.vetcare.facturacion.model.MedioPago;
import com.vetcare.facturacion.model.Tarifa;
import com.vetcare.facturacion.model.Tarifa.CambioTarifa;
import com.vetcare.facturacion.model.TipoServicioTarifa;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * DTOs de tarifas, facturas, pagos, caja y reportes de ms-facturacion (HU-061 a HU-072).
 */
public final class FacturacionDtos {

	private FacturacionDtos() {
	}

	public record ActualizarTarifaRequest(
			@NotNull(message = "es obligatorio")
			@Positive(message = "debe ser mayor a cero")
			BigDecimal precio,

			String descripcion,

			@PositiveOrZero(message = "no puede ser negativo")
			BigDecimal ivaPct) {
	}

	public record TarifaResponse(
			String id,
			TipoServicioTarifa servicio,
			String descripcion,
			BigDecimal precio,
			BigDecimal ivaPct,
			List<CambioTarifa> historial) {

		public static TarifaResponse de(Tarifa t) {
			return new TarifaResponse(
					t.getId(),
					t.getServicio(),
					t.getDescripcion(),
					t.getPrecio(),
					t.getIvaPct() != null ? t.getIvaPct() : BigDecimal.ZERO,
					t.getHistorial() != null ? t.getHistorial() : List.of());
		}
	}

	public record GenerarFacturaRequest(
			@NotBlank(message = "es obligatorio")
			String mascotaId,

			@DecimalMin(value = "0.0", message = "no puede ser negativo")
			@DecimalMax(value = "100.0", message = "no puede superar el 100 %")
			BigDecimal descuentoPct) {
	}

	public record AplicarDescuentoRequest(
			@NotNull(message = "es obligatorio")
			@DecimalMin(value = "0.0", message = "no puede ser negativo")
			@DecimalMax(value = "100.0", message = "no puede superar el 100 %")
			BigDecimal descuentoPct) {
	}

	public record RegistrarPagoRequest(
			@NotNull(message = "es obligatorio")
			MedioPago medio,

			@NotNull(message = "es obligatorio")
			@Positive(message = "debe ser mayor a cero")
			BigDecimal valor) {
	}

	public record AnularFacturaRequest(
			@NotBlank(message = "es obligatorio")
			String motivo) {
	}

	public record FacturaResponse(
			String id,
			String numero,
			String mascotaId,
			String mascotaNombre,
			String mascotaCodigo,
			String propietarioId,
			String propietarioNombre,
			String propietarioCorreo,
			LocalDateTime fechaEmision,
			List<ItemFactura> items,
			BigDecimal subtotal,
			BigDecimal descuentoPct,
			BigDecimal valorDescuento,
			BigDecimal iva,
			BigDecimal total,
			BigDecimal totalPagado,
			BigDecimal saldoPendiente,
			EstadoFactura estado,
			List<PagoFactura> pagos,
			String motivoAnulacion,
			LocalDateTime fechaAnulacion) {

		public static FacturaResponse de(Factura f) {
			BigDecimal pagado = f.getPagos() == null ? BigDecimal.ZERO
					: f.getPagos().stream()
							.map(p -> p.getValor() != null ? p.getValor() : BigDecimal.ZERO)
							.reduce(BigDecimal.ZERO, BigDecimal::add);
			BigDecimal total = f.getTotal() != null ? f.getTotal() : BigDecimal.ZERO;
			BigDecimal saldo = f.getEstado() == EstadoFactura.ANULADA
					? BigDecimal.ZERO
					: total.subtract(pagado).max(BigDecimal.ZERO);
			return new FacturaResponse(
					f.getId(),
					f.getNumero(),
					f.getMascotaId(),
					f.getMascotaNombre(),
					f.getMascotaCodigo(),
					f.getPropietarioId(),
					f.getPropietarioNombre(),
					f.getPropietarioCorreo(),
					f.getFechaEmision(),
					f.getItems() != null ? f.getItems() : List.of(),
					f.getSubtotal(),
					f.getDescuentoPct(),
					f.getValorDescuento(),
					f.getIva(),
					total,
					pagado,
					saldo,
					f.getEstado(),
					f.getPagos() != null ? f.getPagos() : List.of(),
					f.getMotivoAnulacion(),
					f.getFechaAnulacion());
		}
	}

	public record AperturaCajaRequest(
			@NotNull(message = "es obligatorio")
			@PositiveOrZero(message = "no puede ser negativo")
			BigDecimal montoInicial) {
	}

	public record CierreCajaRequest(
			@NotNull(message = "es obligatorio")
			@PositiveOrZero(message = "no puede ser negativo")
			BigDecimal montoContado) {
	}

	public record CajaResponse(
			String id,
			String cajeroId,
			String cajeroNombre,
			LocalDateTime fechaApertura,
			BigDecimal montoInicial,
			LocalDateTime fechaCierre,
			BigDecimal efectivoRecibido,
			BigDecimal montoEsperado,
			BigDecimal montoContado,
			BigDecimal diferencia,
			boolean abierta) {

		public static CajaResponse de(Caja c) {
			return new CajaResponse(
					c.getId(),
					c.getCajeroId(),
					c.getCajeroNombre(),
					c.getFechaApertura(),
					c.getMontoInicial(),
					c.getFechaCierre(),
					c.getEfectivoRecibido(),
					c.getMontoEsperado(),
					c.getMontoContado(),
					c.getDiferencia(),
					c.isAbierta());
		}
	}

	public record ResumenFacturacionResponse(
			LocalDate desde,
			LocalDate hasta,
			long totalFacturasEmitidas,
			long facturasPagadas,
			long facturasPendientes,
			long facturasAnuladas,
			BigDecimal ingresosTotales,
			Map<String, BigDecimal> ingresosPorServicio,
			Map<String, BigDecimal> ingresosPorMedioPago) {
	}

	public record TableroAdminResponse(
			LocalDate desde,
			LocalDate hasta,
			ResumenFacturacionResponse facturacion,
			Map<String, Object> agenda,
			Map<String, Object> historiaClinica,
			Map<String, Object> farmacia) {
	}
}

