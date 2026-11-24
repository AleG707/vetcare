package com.vetcare.common.auditoria;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vetcare.common.dto.PaginaRespuesta;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Consulta de la auditoría del microservicio (HU-009). Solo ADMINISTRADOR.
 */
@RestController
@RequestMapping("/api/auditoria")
@Tag(name = "Auditoría", description = "Registro de accesos y operaciones críticas (HU-009)")
public class AuditoriaController {

	private final AuditoriaService auditoriaService;

	public AuditoriaController(AuditoriaService auditoriaService) {
		this.auditoriaService = auditoriaService;
	}

	@GetMapping
	@PreAuthorize("hasRole('ADMINISTRADOR')")
	@Operation(summary = "Consultar la auditoría", description = "Filtra por usuario, acción y rango de fechas; "
			+ "ordena de la más reciente a la más antigua.")
	@ApiResponse(responseCode = "200", description = "Página de registros")
	@ApiResponse(responseCode = "401", description = "Sin autenticar")
	@ApiResponse(responseCode = "403", description = "Sin permiso")
	public PaginaRespuesta<RegistroAuditoria> consultar(
			@RequestParam(required = false) String usuario,
			@RequestParam(required = false) String accion,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
			@RequestParam(defaultValue = "0") int pagina,
			@RequestParam(defaultValue = "20") int tamano) {
		return auditoriaService.consultar(usuario, accion, desde, hasta, Math.max(pagina, 0),
				Math.min(Math.max(tamano, 1), 100));
	}
}

