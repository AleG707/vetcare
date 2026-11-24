package com.vetcare.common.security;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.vetcare.common.dto.ErrorRespuesta;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

/**
 * Configuración de seguridad compartida por los 5 microservicios (HU-003).
 * <ul>
 * <li>Sin sesión (stateless), validación del JWT con {@code oauth2ResourceServer().jwt()}.</li>
 * <li>Públicos: {@code /api/auth/**}, Swagger y {@code /actuator/health}.</li>
 * <li>El claim {@code rol} se convierte en {@code ROLE_<ROL>} para usar {@code @PreAuthorize}.</li>
 * <li>Sin token → 401; rol sin permiso → 403, ambos con {@link ErrorRespuesta}.</li>
 * </ul>
 */
@Configuration
@EnableMethodSecurity
@EnableConfigurationProperties(JwtProperties.class)
public class SeguridadConfig {

	private static final String[] RUTAS_PUBLICAS = { "/api/auth/**", "/swagger-ui.html", "/swagger-ui/**",
			"/v3/api-docs/**", "/actuator/health", "/actuator/health/**", "/error" };

	@Bean
	SecretKey claveJwt(JwtProperties propiedades) {
		String secreto = propiedades.secret();
		if (secreto == null || secreto.getBytes(StandardCharsets.UTF_8).length < 32) {
			throw new IllegalStateException(
					"JWT_SECRET no está definido o tiene menos de 32 caracteres. Configúralo en el archivo .env");
		}
		return new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
	}

	@Bean
	JwtEncoder jwtEncoder(SecretKey claveJwt) {
		return new NimbusJwtEncoder(new ImmutableSecret<>(claveJwt));
	}

	@Bean
	JwtDecoder jwtDecoder(SecretKey claveJwt) {
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(claveJwt).macAlgorithm(MacAlgorithm.HS256).build();
		decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(JwtService.EMISOR));
		return decoder;
	}

	@Bean
	JwtService jwtService(JwtEncoder jwtEncoder, JwtProperties propiedades) {
		return new JwtService(jwtEncoder, propiedades);
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	JwtAuthenticationConverter jwtAuthenticationConverter() {
		JwtGrantedAuthoritiesConverter autoridades = new JwtGrantedAuthoritiesConverter();
		autoridades.setAuthoritiesClaimName(JwtService.CLAIM_ROL);
		autoridades.setAuthorityPrefix("ROLE_");
		JwtAuthenticationConverter convertidor = new JwtAuthenticationConverter();
		convertidor.setJwtGrantedAuthoritiesConverter(autoridades);
		return convertidor;
	}

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationConverter convertidor,
			JsonMapper jsonMapper, @Value("${app.seguridad.rutas-publicas:}") List<String> rutasExtra)
			throws Exception {
		List<String> publicas = new ArrayList<>(List.of(RUTAS_PUBLICAS));
		rutasExtra.stream().filter(r -> r != null && !r.isBlank()).forEach(publicas::add);

		AuthenticationEntryPoint sinAutenticar = (req, res, ex) -> escribirError(jsonMapper, req, res,
				HttpStatus.UNAUTHORIZED, "Autenticación requerida: token ausente, inválido o expirado");
		AccessDeniedHandler sinPermiso = (req, res, ex) -> escribirError(jsonMapper, req, res, HttpStatus.FORBIDDEN,
				"Acceso denegado");

		http.csrf(csrf -> csrf.disable())
				.cors(cors -> cors.disable())
				.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(publicas.toArray(String[]::new)).permitAll()
						.anyRequest().authenticated())
				.oauth2ResourceServer(o -> o
						.jwt(jwt -> jwt.jwtAuthenticationConverter(convertidor))
						.authenticationEntryPoint(sinAutenticar)
						.accessDeniedHandler(sinPermiso))
				.exceptionHandling(e -> e.authenticationEntryPoint(sinAutenticar).accessDeniedHandler(sinPermiso));
		return http.build();
	}

	private static void escribirError(JsonMapper jsonMapper, HttpServletRequest req, HttpServletResponse res,
			HttpStatus status, String mensaje) throws java.io.IOException {
		ErrorRespuesta cuerpo = new ErrorRespuesta(status.value(), status.getReasonPhrase(), mensaje,
				req.getRequestURI());
		res.setStatus(status.value());
		res.setContentType(MediaType.APPLICATION_JSON_VALUE);
		res.setCharacterEncoding(StandardCharsets.UTF_8.name());
		res.getWriter().write(jsonMapper.writeValueAsString(cuerpo));
	}
}

