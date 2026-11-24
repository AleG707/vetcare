package com.vetcare.facturacion.model;

import java.math.BigDecimal;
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
 * Documento de factura consolidada con ítems de consulta, laboratorio, medicamentos, hospitalización y peluquería
 * (HU-061 a HU-070).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "facturas")
public class Factura {

	@Id
	private String id;

	@Indexed(unique = true)
	private String numero;

	@Indexed
	private String mascotaId;

	private String mascotaNombre;

	private String mascotaCodigo;

	@Indexed
	private String propietarioId;

	private String propietarioNombre;

	private String propietarioCorreo;

	@Indexed
	private LocalDateTime fechaEmision;

	@Builder.Default
	private List<ItemFactura> items = new ArrayList<>();

	private BigDecimal subtotal;

	@Builder.Default
	private BigDecimal descuentoPct = BigDecimal.ZERO;

	@Builder.Default
	private BigDecimal valorDescuento = BigDecimal.ZERO;

	@Builder.Default
	private BigDecimal iva = BigDecimal.ZERO;

	private BigDecimal total;

	@Builder.Default
	@Indexed
	private EstadoFactura estado = EstadoFactura.PENDIENTE;

	@Builder.Default
	private List<PagoFactura> pagos = new ArrayList<>();

	private String motivoAnulacion;

	private LocalDateTime fechaAnulacion;

	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class ItemFactura {

		private TipoServicioTarifa tipo;

		private String referenciaId;

		private String descripcion;

		private int cantidad;

		private BigDecimal valorUnitario;

		private BigDecimal iva;

		private BigDecimal subtotal;
	}

	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class PagoFactura {

		private String id;

		private MedioPago medio;

		private BigDecimal valor;

		private LocalDateTime fecha;

		private String responsable;
	}
}

