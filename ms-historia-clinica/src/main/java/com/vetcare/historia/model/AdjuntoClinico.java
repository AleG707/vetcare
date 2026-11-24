package com.vetcare.historia.model;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Archivo adjunto (radiografía, PDF, etc.) en la historia clínica (HU-040).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdjuntoClinico {

	private String id;

	private String consultaId;

	private String nombreArchivo;

	private String tipoContenido;

	private long tamanoBytes;

	private String descripcion;

	private LocalDateTime fechaSubida;

	private String autor;

	private String datosBase64;
}

