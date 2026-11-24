package com.vetcare.farmacia.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.vetcare.farmacia.model.EstadoOrdenCompra;
import com.vetcare.farmacia.model.OrdenCompra;
import com.vetcare.farmacia.model.OrdenCompra.ItemOrdenCompra;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * DTOs de órdenes de compra (HU-058, HU-059, HU-060).
 */
public final class OrdenCompraDtos {

	private OrdenCompraDtos() {
	}

	public record CrearOrdenCompraRequest(
			@NotBlank(message = "es obligatorio")
			String proveedorId,

			@Valid
			List<ItemOrdenRequest> items) {
	}

	public record ItemOrdenRequest(
			@NotBlank(message = "es obligatorio")
			String medicamentoId,

			@Positive(message = "debe ser mayor a cero")
			int cantidadSolicitada) {
	}

	public record ConfirmarOrdenCompraRequest(
			@NotNull(message = "es obligatoria")
			LocalDate fechaEntregaEstimada) {
	}

	public record RecepcionOrdenCompraRequest(
			@NotEmpty(message = "debe incluir los lotes recibidos")
			@Valid
			List<ItemRecepcion> items) {

		public record ItemRecepcion(
				@NotBlank(message = "es obligatorio")
				String medicamentoId,

				@NotBlank(message = "es obligatorio")
				String numeroLote,

				@Positive(message = "debe ser mayor a cero")
				int cantidad,

				@NotNull(message = "es obligatoria")
				LocalDate fechaVencimiento) {
		}
	}

	public record OrdenCompraResponse(
			String id,
			String numero,
			String proveedorId,
			String proveedorNombre,
			List<ItemOrdenCompra> items,
			EstadoOrdenCompra estado,
			LocalDateTime fechaCreacion,
			LocalDate fechaEntregaEstimada,
			LocalDateTime fechaRecepcion) {

		public static OrdenCompraResponse de(OrdenCompra o) {
			return new OrdenCompraResponse(
					o.getId(),
					o.getNumero(),
					o.getProveedorId(),
					o.getProveedorNombre(),
					o.getItems() != null ? o.getItems() : List.of(),
					o.getEstado(),
					o.getFechaCreacion(),
					o.getFechaEntregaEstimada(),
					o.getFechaRecepcion());
		}
	}
}

