package com.vetcare.common.dto;

import java.util.List;

/**
 * Página de resultados genérica (evita serializar {@code PageImpl} directamente).
 */
public record PaginaRespuesta<T>(
		List<T> contenido,
		int pagina,
		int tamano,
		long totalElementos,
		int totalPaginas) {

	public static <T> PaginaRespuesta<T> de(List<T> contenido, int pagina, int tamano, long totalElementos) {
		int totalPaginas = tamano == 0 ? 0 : (int) Math.ceil((double) totalElementos / tamano);
		return new PaginaRespuesta<>(contenido, pagina, tamano, totalElementos, totalPaginas);
	}
}

