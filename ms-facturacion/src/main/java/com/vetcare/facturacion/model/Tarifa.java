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
 * Tarifa de servicio con historial de cambios (HU-062).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "tarifas")
public class Tarifa {

	@Id
	private String id;

	@Indexed(unique = true)
	private TipoServicioTarifa servicio;

	private String descripcion;

	private BigDecimal precio;

	@Builder.Default
	private BigDecimal ivaPct = BigDecimal.ZERO;

	@Builder.Default
	private List<CambioTarifa> historial = new ArrayList<>();

	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class CambioTarifa {

		private BigDecimal precioAnterior;

		private BigDecimal precioNuevo;

		private LocalDateTime fecha;

		private String responsable;
	}
}

