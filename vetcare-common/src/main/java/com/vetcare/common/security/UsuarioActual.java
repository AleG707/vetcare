package com.vetcare.common.security;

import java.util.Optional;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import com.vetcare.common.exception.AccesoDenegadoException;

/**
 * Acceso al usuario autenticado del request actual (a partir del JWT).
 */
public final class UsuarioActual {

	private UsuarioActual() {
	}

	/** Usuario del token; lanza 403 si no hay un JWT en el contexto. */
	public static UsuarioToken obtener() {
		return buscar().orElseThrow(() -> new AccesoDenegadoException("Acceso denegado"));
	}

	public static Optional<UsuarioToken> buscar() {
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth instanceof JwtAuthenticationToken jwtAuth) {
			return Optional.of(desdeJwt(jwtAuth.getToken()));
		}
		return Optional.empty();
	}

	/** Valor del token del request actual, si existe. */
	public static Optional<String> tokenActual() {
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth instanceof JwtAuthenticationToken jwtAuth) {
			return Optional.of(jwtAuth.getToken().getTokenValue());
		}
		return Optional.empty();
	}

	public static UsuarioToken desdeJwt(Jwt jwt) {
		String rol = jwt.getClaimAsString(JwtService.CLAIM_ROL);
		return new UsuarioToken(
				jwt.getSubject(),
				jwt.getClaimAsString(JwtService.CLAIM_CORREO),
				jwt.getClaimAsString(JwtService.CLAIM_NOMBRE),
				rol == null ? null : Rol.valueOf(rol),
				jwt.getClaimAsString(JwtService.CLAIM_PROPIETARIO),
				jwt.getClaimAsString(JwtService.CLAIM_PROVEEDOR));
	}

	/** Texto del responsable de la operación actual (para kardex, auditoría, resultados, etc.). */
	public static String responsable() {
		return buscar().map(UsuarioToken::descripcion).orElse("Sistema VetCare");
	}
}

