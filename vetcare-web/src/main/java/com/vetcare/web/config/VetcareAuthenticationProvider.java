package com.vetcare.web.config;

import com.vetcare.common.security.Rol;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;
import java.util.Map;

@Component
public class VetcareAuthenticationProvider implements AuthenticationProvider {

    private final RestClient pacientesRestClient;

    public VetcareAuthenticationProvider(@Qualifier("pacientesRestClient") RestClient pacientesRestClient) {
        this.pacientesRestClient = pacientesRestClient;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        String correo = authentication.getName();
        String password = authentication.getCredentials() != null ? authentication.getCredentials().toString() : "";

        try {
            Map<String, Object> respuesta = pacientesRestClient.post()
                    .uri("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("correo", correo, "contrasena", password))
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            if (respuesta == null || respuesta.get("token") == null) {
                throw new BadCredentialsException("Credenciales inválidas");
            }

            Map<String, Object> usuario = (respuesta.get("usuario") instanceof Map<?, ?> u)
                    ? (Map<String, Object>) u
                    : respuesta;

            Rol rol = Rol.valueOf(String.valueOf(usuario.get("rol")));
            UsuarioSesion sesion = new UsuarioSesion(
                    String.valueOf(respuesta.get("token")),
                    String.valueOf(usuario.get("id")),
                    String.valueOf(usuario.get("nombre")),
                    String.valueOf(usuario.get("correo")),
                    rol,
                    usuario.get("propietarioId") != null ? String.valueOf(usuario.get("propietarioId")) : null,
                    usuario.get("proveedorId") != null ? String.valueOf(usuario.get("proveedorId")) : null
            );

            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest request = attrs.getRequest();
                HttpSession httpSession = request.getSession(true);
                httpSession.setAttribute(UsuarioSesion.SESSION_ATTR, sesion);
            }

            return new UsernamePasswordAuthenticationToken(
                    sesion,
                    null,
                    List.of(new SimpleGrantedAuthority(rol.autoridad()))
            );
        } catch (ApiException ex) {
            throw new BadCredentialsException(ex.getMessage(), ex);
        } catch (Exception ex) {
            throw new BadCredentialsException("No fue posible autenticar con ms-pacientes: " + ex.getMessage(), ex);
        }
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
