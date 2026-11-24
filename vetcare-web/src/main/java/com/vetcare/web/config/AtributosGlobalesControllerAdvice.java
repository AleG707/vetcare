package com.vetcare.web.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice
public class AtributosGlobalesControllerAdvice {

    @Value("${app.datos-semilla:true}")
    private boolean datosSemillaActivo;

    @ModelAttribute
    public void agregarAtributosGlobales(HttpServletRequest request, Model model) {
        model.addAttribute("datosSemillaActivo", datosSemillaActivo);
        model.addAttribute("rutaActual", request.getRequestURI());

        HttpSession session = request.getSession(false);
        if (session != null) {
            Object obj = session.getAttribute(UsuarioSesion.SESSION_ATTR);
            if (obj instanceof UsuarioSesion sesion) {
                model.addAttribute("usuarioActual", sesion);
                model.addAttribute("rolActual", sesion.rol() != null ? sesion.rol().name() : "");
            }
        }
    }

    @ExceptionHandler(ApiException.class)
    public String manejarApiException(ApiException ex,
                                      HttpServletRequest request,
                                      RedirectAttributes redirectAttributes) {
        if (ex.getEstadoHttp() == 401) {
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            return "redirect:/login?expirado=true";
        }

        redirectAttributes.addFlashAttribute("mensajeError",
                ex.getMessage() + (ex.getCodigo() != null ? " [" + ex.getCodigo() + "]" : ""));
        if (ex.getDetalles() != null && !ex.getDetalles().isEmpty()) {
            redirectAttributes.addFlashAttribute("detallesError", ex.getDetalles());
        }

        String referer = request.getHeader("Referer");
        if (puedeVolverAlReferer(referer, request)) {
            return "redirect:" + referer;
        }
        // /perfil no consulta ningún microservicio: puede mostrar el error sin riesgo de volver a fallar.
        return "redirect:/perfil";
    }

    /**
     * Una página que falla al cargarse no puede ser su propio destino: el navegador conserva el Referer al seguir la
     * redirección y la repetiría sin fin. En un POST sí es válido, porque se vuelve al formulario que lo envió.
     */
    private boolean puedeVolverAlReferer(String referer, HttpServletRequest request) {
        if (referer == null || referer.isBlank() || referer.contains("/login")) {
            return false;
        }
        if (!"GET".equals(request.getMethod())) {
            return true;
        }
        String consulta = request.getQueryString();
        String urlActual = request.getRequestURI() + (consulta != null ? "?" + consulta : "");
        return !referer.endsWith(urlActual);
    }
}

