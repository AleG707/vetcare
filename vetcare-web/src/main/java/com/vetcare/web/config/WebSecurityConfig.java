package com.vetcare.web.config;

import com.vetcare.common.security.Rol;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.csrf.CsrfException;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class WebSecurityConfig {

    private final VetcareAuthenticationProvider authenticationProvider;

    @Bean
    public SecurityFilterChain webSecurityFilterChain(HttpSecurity http) throws Exception {
        http
                .authenticationProvider(authenticationProvider)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/landing", "/inicio", "/login", "/css/**", "/js/**", "/img/**", "/actuator/health", "/actuator/info", "/error").permitAll()
                        .requestMatchers("/recepcion/**").hasAnyRole("RECEPCIONISTA", "VETERINARIO", "AUXILIAR", "ADMINISTRADOR")
                        .requestMatchers("/veterinario/**").hasAnyRole("VETERINARIO", "AUXILIAR", "LABORATORIO", "ADMINISTRADOR")
                        .requestMatchers("/auxiliar/**").hasAnyRole("AUXILIAR", "VETERINARIO", "ADMINISTRADOR")
                        .requestMatchers("/laboratorio/**").hasAnyRole("LABORATORIO", "VETERINARIO", "ADMINISTRADOR")
                        .requestMatchers("/farmacia/**").hasAnyRole("FARMACIA", "VETERINARIO", "ADMINISTRADOR")
                        .requestMatchers("/peluqueria/**").hasAnyRole("PELUQUERIA", "RECEPCIONISTA", "ADMINISTRADOR")
                        .requestMatchers("/caja/**").hasAnyRole("CAJERO", "RECEPCIONISTA", "ADMINISTRADOR")
                        .requestMatchers("/portal/**").hasAnyRole("PROPIETARIO", "ADMINISTRADOR")
                        .requestMatchers("/proveedor/**").hasAnyRole("PROVEEDOR", "FARMACIA", "ADMINISTRADOR")
                        .requestMatchers("/admin/**").hasRole("ADMINISTRADOR")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter("correo")
                        .passwordParameter("password")
                        .successHandler(redireccionPorRolHandler())
                        .failureUrl("/login?error=true")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout=true")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                )
                .exceptionHandling(ex -> ex.accessDeniedHandler(manejadorAccesoDenegado()));

        return http.build();
    }

    /**
     * Un token CSRF vencido no es falta de permisos: ocurre al reenviar un formulario cargado antes de iniciar sesión
     * o de reiniciar la aplicación (p. ej. un segundo clic en "Ingresar" mientras carga el tablero). La petición se
     * sigue rechazando, pero se lleva al usuario a su inicio o al login en lugar de mostrar un error 403.
     */
    private AccessDeniedHandler manejadorAccesoDenegado() {
        AccessDeniedHandler porDefecto = new AccessDeniedHandlerImpl();
        return (request, response, ex) -> {
            if (!(ex instanceof CsrfException)) {
                porDefecto.handle(request, response, ex);
                return;
            }
            HttpSession session = request.getSession(false);
            boolean conSesion = session != null && session.getAttribute(UsuarioSesion.SESSION_ATTR) != null;
            response.sendRedirect(conSesion ? "/" : "/login?expirado=true");
        };
    }

    @Bean
    public AuthenticationSuccessHandler redireccionPorRolHandler() {
        return (request, response, authentication) -> {
            Object principal = authentication.getPrincipal();
            if (principal instanceof UsuarioSesion sesion && sesion.rol() != null) {
                response.sendRedirect(rutaInicioPorRol(sesion.rol()));
                return;
            }
            response.sendRedirect("/perfil");
        };
    }

    public static String rutaInicioPorRol(Rol rol) {
        if (rol == null) return "/login";
        return switch (rol) {
            case ADMINISTRADOR -> "/admin/tablero";
            case RECEPCIONISTA -> "/recepcion/agenda";
            case VETERINARIO -> "/veterinario/mi-agenda";
            case AUXILIAR -> "/auxiliar/hospitalizados";
            case LABORATORIO -> "/laboratorio/ordenes";
            case FARMACIA -> "/farmacia/inventario";
            case PELUQUERIA -> "/peluqueria/agenda";
            case CAJERO -> "/caja/facturar";
            case PROPIETARIO -> "/portal/mi-panel";
            case PROVEEDOR -> "/proveedor/mis-ordenes";
        };
    }
}
