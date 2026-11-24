package com.vetcare.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propiedades del JWT. El secreto se lee de la variable de entorno {@code JWT_SECRET}.
 *
 * @param secret            clave HS256 (mínimo 32 caracteres)
 * @param expiracionMinutos duración del token
 */
@ConfigurationProperties(prefix = "jwt")
public record JwtProperties(String secret, Long expiracionMinutos) {

	public long expiracionEfectiva() {
		return expiracionMinutos == null || expiracionMinutos <= 0 ? 480 : expiracionMinutos;
	}
}

