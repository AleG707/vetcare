package com.vetcare.common.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.vetcare.common.dto.ErrorRespuesta;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

/**
 * Manejo global de errores (HU-079): toda respuesta de error usa {@link ErrorRespuesta}.
 */
@RestControllerAdvice
public class ManejadorGlobalErrores {

	private static final Logger log = LoggerFactory.getLogger(ManejadorGlobalErrores.class);

	@ExceptionHandler(VetcareException.class)
	public ResponseEntity<ErrorRespuesta> manejarVetcare(VetcareException ex, HttpServletRequest req) {
		return responder(ex.getStatus(), ex.getMessage(), req, null);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorRespuesta> manejarValidacion(MethodArgumentNotValidException ex,
			HttpServletRequest req) {
		Map<String, String> campos = new LinkedHashMap<>();
		for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
			campos.putIfAbsent(fe.getField(), fe.getDefaultMessage());
		}
		ex.getBindingResult().getGlobalErrors()
				.forEach(ge -> campos.putIfAbsent(ge.getObjectName(), ge.getDefaultMessage()));
		String mensaje = campos.isEmpty() ? "Datos inválidos"
				: "Datos inválidos: " + String.join("; ", campos.entrySet().stream()
						.map(e -> e.getKey() + " " + e.getValue()).toList());
		return responder(HttpStatus.BAD_REQUEST, mensaje, req, campos);
	}

	@ExceptionHandler(HandlerMethodValidationException.class)
	public ResponseEntity<ErrorRespuesta> manejarValidacionMetodo(HandlerMethodValidationException ex,
			HttpServletRequest req) {
		Map<String, String> campos = new LinkedHashMap<>();
		ex.getParameterValidationResults().forEach(r -> r.getResolvableErrors().forEach(
				e -> campos.putIfAbsent(r.getMethodParameter().getParameterName(), e.getDefaultMessage())));
		return responder(HttpStatus.BAD_REQUEST, "Datos inválidos", req, campos);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ErrorRespuesta> manejarRestricciones(ConstraintViolationException ex,
			HttpServletRequest req) {
		Map<String, String> campos = new LinkedHashMap<>();
		ex.getConstraintViolations()
				.forEach(v -> campos.putIfAbsent(v.getPropertyPath().toString(), v.getMessage()));
		return responder(HttpStatus.BAD_REQUEST, "Datos inválidos", req, campos);
	}

	@ExceptionHandler({ HttpMessageNotReadableException.class, MissingServletRequestParameterException.class,
			MethodArgumentTypeMismatchException.class })
	public ResponseEntity<ErrorRespuesta> manejarPeticionInvalida(Exception ex, HttpServletRequest req) {
		String mensaje = "El cuerpo de la petición no es válido";
		if (ex instanceof MissingServletRequestParameterException m) {
			mensaje = "Falta el parámetro '" + m.getParameterName() + "'";
		} else if (ex instanceof MethodArgumentTypeMismatchException m) {
			mensaje = "Valor inválido para '" + m.getName() + "'";
		}
		return responder(HttpStatus.BAD_REQUEST, mensaje, req, null);
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ErrorRespuesta> manejarAccesoDenegado(AccessDeniedException ex, HttpServletRequest req) {
		return responder(HttpStatus.FORBIDDEN, "Acceso denegado", req, null);
	}

	@ExceptionHandler(DuplicateKeyException.class)
	public ResponseEntity<ErrorRespuesta> manejarDuplicado(DuplicateKeyException ex, HttpServletRequest req) {
		return responder(HttpStatus.CONFLICT, "El registro ya existe", req, null);
	}

	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<ErrorRespuesta> manejarArchivoGrande(MaxUploadSizeExceededException ex,
			HttpServletRequest req) {
		return responder(HttpStatus.CONTENT_TOO_LARGE, "El archivo supera el tamaño máximo permitido", req, null);
	}

	@ExceptionHandler(ResourceAccessException.class)
	public ResponseEntity<ErrorRespuesta> manejarServicioCaido(ResourceAccessException ex, HttpServletRequest req) {
		log.warn("Servicio remoto no disponible: {}", ex.getMessage());
		return responder(HttpStatus.SERVICE_UNAVAILABLE, "Un servicio requerido no está disponible", req, null);
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ErrorRespuesta> manejarRutaInexistente(NoResourceFoundException ex,
			HttpServletRequest req) {
		return responder(HttpStatus.NOT_FOUND, "Recurso no encontrado", req, null);
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ErrorRespuesta> manejarMetodo(HttpRequestMethodNotSupportedException ex,
			HttpServletRequest req) {
		return responder(HttpStatus.METHOD_NOT_ALLOWED, "Método no permitido", req, null);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorRespuesta> manejarGeneral(Exception ex, HttpServletRequest req) {
		log.error("Error no controlado en {}", req.getRequestURI(), ex);
		return responder(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor", req, null);
	}

	private ResponseEntity<ErrorRespuesta> responder(HttpStatus status, String mensaje, HttpServletRequest req,
			Map<String, String> campos) {
		ErrorRespuesta cuerpo = new ErrorRespuesta(status.value(), status.getReasonPhrase(), mensaje,
				req.getRequestURI(), campos == null || campos.isEmpty() ? null : campos);
		return ResponseEntity.status(status).body(cuerpo);
	}
}
