package com.vetcare.historia.model;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Nota aclaratoria agregada a una consulta ya cerrada (HU-035).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotaAclaratoria {

	private LocalDateTime fecha;

	private String autor;

	private String texto;
}

