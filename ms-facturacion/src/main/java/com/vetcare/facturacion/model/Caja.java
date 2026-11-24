package com.vetcare.facturacion.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Apertura y cierre de caja por turno (HU-066).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "cajas")
public class Caja {

	@Id
	private String id;

	@Indexed
	private String cajeroId;

	private String cajeroNombre;

	private LocalDateTime fechaApertura;

	private BigDecimal montoInicial;

	private LocalDateTime fechaCierre;

	private BigDecimal efectivoRecibido;

	private BigDecimal montoEsperado;

	private BigDecimal montoContado;

	private BigDecimal diferencia;

	@Builder.Default
	@Indexed
	private boolean abierta = true;
}

