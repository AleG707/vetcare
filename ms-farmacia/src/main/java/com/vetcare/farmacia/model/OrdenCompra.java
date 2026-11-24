package com.vetcare.farmacia.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Orden de compra asignada a un proveedor (HU-058, HU-059, HU-060).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "ordenes_compra")
public class OrdenCompra {

	@Id
	private String id;

	@Indexed(unique = true)
	private String numero;

	@Indexed
	private String proveedorId;

	private String proveedorNombre;

	@Builder.Default
	private List<ItemOrdenCompra> items = new ArrayList<>();

	@Builder.Default
	@Indexed
	private EstadoOrdenCompra estado = EstadoOrdenCompra.ENVIADA;

	private LocalDateTime fechaCreacion;

	private LocalDate fechaEntregaEstimada;

	private LocalDateTime fechaRecepcion;

	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class ItemOrdenCompra {

		private String medicamentoId;

		private String medicamentoNombre;

		private int cantidadSolicitada;

		@Builder.Default
		private int cantidadRecibida = 0;
	}
}

