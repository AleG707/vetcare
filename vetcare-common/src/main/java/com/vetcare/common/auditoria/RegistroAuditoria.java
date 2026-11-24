package com.vetcare.common.auditoria;

import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Registro de auditoría de accesos y operaciones críticas (HU-009).
 * Cada microservicio lo guarda en la colección {@code auditoria} de su propia base de datos.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "auditoria")
public class RegistroAuditoria {

	@Id
	private String id;

	private String usuarioId;

	private String usuario;

	private String rol;

	@Indexed
	private String accion;

	/** Documento afectado (p. ej. número de factura, id de despacho). */
	private String documento;

	private String detalle;

	private String servicio;

	@Indexed
	private LocalDateTime fecha;
}

