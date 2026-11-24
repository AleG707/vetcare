package com.vetcare.historia.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.vetcare.historia.dto.AbrirConsultaRequest;
import com.vetcare.historia.dto.ActualizarConsultaRequest;
import com.vetcare.historia.dto.EmitirFormulaRequest;
import com.vetcare.historia.dto.OrdenLaboratorioRequest;
import com.vetcare.historia.dto.SignosVitalesRequest;
import com.vetcare.historia.model.ConsultaMedica;
import com.vetcare.historia.model.EstadoConsulta;
import com.vetcare.historia.model.FormulaMedica;
import com.vetcare.historia.model.OrdenLaboratorio;
import com.vetcare.historia.service.HistoriaClinicaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Endpoints de consultas médicas, signos vitales, órdenes de laboratorio y fórmulas (HU-031 a HU-035, HU-041, HU-045).
 */
@RestController
@RequestMapping("/api/consultas")
@Tag(name = "Consultas Médicas", description = "Apertura de consulta, signos vitales, atención clínica, órdenes y fórmulas")
public class ConsultaController {

	private final HistoriaClinicaService historiaService;

	public ConsultaController(HistoriaClinicaService historiaService) {
		this.historiaService = historiaService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('VETERINARIO','ADMINISTRADOR')")
	@Operation(summary = "Abrir una consulta a partir de una cita en espera (HU-031)")
	@ApiResponse(responseCode = "201", description = "Consulta abierta y cita en estado EN_ATENCION")
	@ApiResponse(responseCode = "409", description = "La cita no está en estado EN_ESPERA")
	public ConsultaMedica abrir(@Valid @RequestBody AbrirConsultaRequest request) {
		return historiaService.abrirConsulta(request);
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('VETERINARIO','AUXILIAR','LABORATORIO','RECEPCIONISTA','ADMINISTRADOR')")
	@Operation(summary = "Listar consultas filtrando por estado y veterinario")
	@ApiResponse(responseCode = "200", description = "Lista de consultas")
	public List<ConsultaMedica> listar(
			@RequestParam(required = false) EstadoConsulta estado,
			@RequestParam(required = false) String veterinarioId) {
		return historiaService.listarConsultas(estado, veterinarioId);
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('VETERINARIO','AUXILIAR','LABORATORIO','RECEPCIONISTA','ADMINISTRADOR')")
	@Operation(summary = "Obtener una consulta por su id")
	@ApiResponse(responseCode = "200", description = "Consulta encontrada")
	@ApiResponse(responseCode = "404", description = "Consulta no encontrada")
	public ConsultaMedica obtener(@PathVariable String id) {
		return historiaService.obtenerConsulta(id);
	}

	@PostMapping("/{id}/signos-vitales")
	@PreAuthorize("hasAnyRole('AUXILIAR','VETERINARIO','ADMINISTRADOR')")
	@Operation(summary = "Registrar los signos vitales antes o durante la consulta (HU-032)")
	@ApiResponse(responseCode = "200", description = "Signos vitales registrados")
	@ApiResponse(responseCode = "400", description = "Valor fuera de rango")
	public ConsultaMedica registrarSignosVitales(
			@PathVariable String id,
			@Valid @RequestBody SignosVitalesRequest request) {
		return historiaService.registrarSignosVitales(id, request);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAnyRole('VETERINARIO','ADMINISTRADOR')")
	@Operation(summary = "Registrar anamnesis, examen físico, diagnóstico y plan de tratamiento (HU-033)")
	@ApiResponse(responseCode = "200", description = "Datos clínicos actualizados")
	@ApiResponse(responseCode = "409", description = "Consulta ya cerrada")
	public ConsultaMedica actualizar(
			@PathVariable String id,
			@RequestBody ActualizarConsultaRequest request) {
		return historiaService.actualizarConsulta(id, request);
	}

	@PatchMapping("/{id}/cerrar")
	@PreAuthorize("hasAnyRole('VETERINARIO','ADMINISTRADOR')")
	@Operation(summary = "Cerrar la consulta (HU-035)")
	@ApiResponse(responseCode = "200", description = "Consulta cerrada y pendiente de facturar")
	@ApiResponse(responseCode = "400", description = "Diagnóstico obligatorio")
	public ConsultaMedica cerrar(@PathVariable String id) {
		return historiaService.cerrarConsulta(id);
	}

	@PostMapping("/{id}/ordenes-laboratorio")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('VETERINARIO','ADMINISTRADOR')")
	@Operation(summary = "Crear orden de laboratorio desde la consulta (HU-041)")
	@ApiResponse(responseCode = "201", description = "Orden de laboratorio creada en estado PENDIENTE")
	public OrdenLaboratorio crearOrdenLaboratorio(
			@PathVariable String id,
			@Valid @RequestBody OrdenLaboratorioRequest request) {
		return historiaService.crearOrdenLaboratorio(id, request);
	}

	@PostMapping("/{id}/formulas")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('VETERINARIO','ADMINISTRADOR')")
	@Operation(summary = "Emitir una fórmula médica con vigencia de 30 días y verificación de alergias (HU-045, RN-02)")
	@ApiResponse(responseCode = "201", description = "Fórmula emitida en estado VIGENTE")
	@ApiResponse(responseCode = "422", description = "Alergia detectada sin confirmación médica")
	public FormulaMedica emitirFormula(
			@PathVariable String id,
			@Valid @RequestBody EmitirFormulaRequest request) {
		return historiaService.emitirFormula(id, request);
	}
}

