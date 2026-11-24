package com.vetcare.web.controller;

import com.vetcare.web.client.PacientesWebClient;
import com.vetcare.web.config.UsuarioSesion;
import com.vetcare.web.config.WebSecurityConfig;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class AuthWebController {

    private final PacientesWebClient pacientesWebClient;

    @GetMapping("/")
    public String inicio(HttpSession session) {
        if (session != null) {
            Object obj = session.getAttribute(UsuarioSesion.SESSION_ATTR);
            if (obj instanceof UsuarioSesion sesion && sesion.rol() != null) {
                return "redirect:" + WebSecurityConfig.rutaInicioPorRol(sesion.rol());
            }
        }
        return "landing";
    }

    @GetMapping({"/landing", "/inicio"})
    public String landing() {
        return "landing";
    }

    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }

    @GetMapping("/perfil")
    public String perfil() {
        return "auth/perfil";
    }

    @PostMapping("/perfil/password")
    public String cambiarPassword(@RequestParam String passwordActual,
                                  @RequestParam String passwordNueva,
                                  RedirectAttributes redirectAttributes) {
        pacientesWebClient.cambiarPassword(passwordActual, passwordNueva);
        redirectAttributes.addFlashAttribute("mensajeExito", "Contraseña actualizada exitosamente.");
        return "redirect:/perfil";
    }
}
