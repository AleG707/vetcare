package com.vetcare.common.auditoria;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import com.vetcare.common.dto.PaginaRespuesta;
import com.vetcare.common.security.UsuarioActual;
import com.vetcare.common.security.UsuarioToken;

/**
 * Registra y consulta la auditoría de operaciones críticas (HU-009): inicios de sesión, anulaciones, despachos,
 * cambios de estado, etc. Un fallo al auditar nunca interrumpe la operación de negocio.
 */
@Service
public class AuditoriaService {

	private static final Logger log = LoggerFactory.getLogger(AuditoriaService.class);

	private final MongoTemplate mongoTemplate;
	private final String servicio;

	public AuditoriaService(MongoTemplate mongoTemplate, @Value("${spring.application.name:vetcare}") String servicio) {
		this.mongoTemplate = mongoTemplate;
		this.servicio = servicio;
	}

	/** Registra la acción con el usuario del token actual. */
	public void registrar(String accion, String documento, String detalle) {
		UsuarioToken usuario = UsuarioActual.buscar().orElse(null);
		registrar(usuario == null ? null : usuario.id(), usuario == null ? "Sistema VetCare" : usuario.descripcion(),
				usuario == null || usuario.rol() == null ? null : usuario.rol().name(), accion, documento, detalle);
	}

	/** Registra la acción con un usuario explícito (p. ej. en el inicio de sesión, cuando aún no hay token). */
	public void registrar(String usuarioId, String usuario, String rol, String accion, String documento,
			String detalle) {
		try {
			mongoTemplate.insert(RegistroAuditoria.builder()
					.usuarioId(usuarioId)
					.usuario(usuario)
					.rol(rol)
					.accion(accion)
					.documento(documento)
					.detalle(detalle)
					.servicio(servicio)
					.fecha(LocalDateTime.now())
					.build());
		} catch (RuntimeException e) {
			log.warn("No se pudo registrar la auditoría de {} sobre {}: {}", accion, documento, e.getMessage());
		}
	}

	public PaginaRespuesta<RegistroAuditoria> consultar(String usuario, String accion, LocalDate desde,
			LocalDate hasta, int pagina, int tamano) {
		Query query = new Query();
		if (usuario != null && !usuario.isBlank()) {
			query.addCriteria(Criteria.where("usuario").regex(java.util.regex.Pattern.quote(usuario), "i"));
		}
		if (accion != null && !accion.isBlank()) {
			query.addCriteria(Criteria.where("accion").is(accion));
		}
		if (desde != null || hasta != null) {
			Criteria fecha = Criteria.where("fecha");
			if (desde != null) {
				fecha = fecha.gte(desde.atStartOfDay());
			}
			if (hasta != null) {
				fecha = fecha.lt(hasta.plusDays(1).atStartOfDay());
			}
			query.addCriteria(fecha);
		}
		long total = mongoTemplate.count(query, RegistroAuditoria.class);
		query.with(Sort.by(Sort.Direction.DESC, "fecha")).skip((long) pagina * tamano).limit(tamano);
		List<RegistroAuditoria> contenido = mongoTemplate.find(query, RegistroAuditoria.class);
		return PaginaRespuesta.de(contenido, pagina, tamano, total);
	}
}

