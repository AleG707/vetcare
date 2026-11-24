package com.vetcare.common.security;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

/**
 * Genera los JWT de VetCare con {@code NimbusJwtEncoder} (HS256).
 * El token lleva {@code sub} (id del usuario), {@code correo}, {@code nombre}, {@code rol} y,
 * si aplica, {@code propietarioId} o {@code proveedorId}.
 */
public class JwtService {

	public static final String EMISOR = "vetcare";
	public static final String CLAIM_ROL = "rol";
	public static final String CLAIM_CORREO = "correo";
	public static final String CLAIM_NOMBRE = "nombre";
	public static final String CLAIM_PROPIETARIO = "propietarioId";
	public static final String CLAIM_PROVEEDOR = "proveedorId";

	/** Identificador del usuario técnico con el que los servicios se llaman entre sí sin usuario en contexto. */
	public static final String USUARIO_SISTEMA = "sistema";

	private final JwtEncoder encoder;
	private final JwtProperties propiedades;

	public JwtService(JwtEncoder encoder, JwtProperties propiedades) {
		this.encoder = encoder;
		this.propiedades = propiedades;
	}

	/** Token generado y su fecha de expiración. */
	public record TokenGenerado(String token, Instant expiraEn) {
	}

	public TokenGenerado generarToken(UsuarioToken usuario) {
		Instant ahora = Instant.now();
		Instant expira = ahora.plus(propiedades.expiracionEfectiva(), ChronoUnit.MINUTES);
		JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
				.issuer(EMISOR)
				.issuedAt(ahora)
				.expiresAt(expira)
				.subject(usuario.id())
				.claim(CLAIM_CORREO, usuario.correo())
				.claim(CLAIM_ROL, usuario.rol().name());
		if (usuario.nombre() != null) {
			claims.claim(CLAIM_NOMBRE, usuario.nombre());
		}
		if (usuario.propietarioId() != null) {
			claims.claim(CLAIM_PROPIETARIO, usuario.propietarioId());
		}
		if (usuario.proveedorId() != null) {
			claims.claim(CLAIM_PROVEEDOR, usuario.proveedorId());
		}
		JwsHeader cabecera = JwsHeader.with(MacAlgorithm.HS256).build();
		String token = encoder.encode(JwtEncoderParameters.from(cabecera, claims.build())).getTokenValue();
		return new TokenGenerado(token, expira);
	}

	/**
	 * Token técnico (rol ADMINISTRADOR, 5 minutos) para las llamadas entre servicios que no tienen un usuario
	 * en contexto: datos semilla y tareas programadas.
	 */
	public String generarTokenSistema() {
		Instant ahora = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(EMISOR)
				.issuedAt(ahora)
				.expiresAt(ahora.plus(5, ChronoUnit.MINUTES))
				.subject(USUARIO_SISTEMA)
				.claim(CLAIM_CORREO, "sistema@vetcare.com")
				.claim(CLAIM_NOMBRE, "Sistema VetCare")
				.claim(CLAIM_ROL, Rol.ADMINISTRADOR.name())
				.build();
		JwsHeader cabecera = JwsHeader.with(MacAlgorithm.HS256).build();
		return encoder.encode(JwtEncoderParameters.from(cabecera, claims)).getTokenValue();
	}
}

