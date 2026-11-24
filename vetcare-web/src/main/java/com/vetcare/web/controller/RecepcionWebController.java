package com.vetcare.web.controller;

import com.vetcare.web.client.AgendaWebClient;
import com.vetcare.web.client.HistoriaWebClient;
import com.vetcare.web.client.PacientesWebClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.*;

@Controller
@RequestMapping("/recepcion")
@RequiredArgsConstructor
public class RecepcionWebController {

    private final PacientesWebClient pacientesWebClient;
    private final AgendaWebClient agendaWebClient;
    private final HistoriaWebClient historiaWebClient;

    @GetMapping("/propietarios")
    public String listarPropietarios(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("q", q);
        model.addAttribute("propietarios", pacientesWebClient.listarPropietarios(q));
        return "recepcion/propietarios";
    }

    @PostMapping("/propietarios")
    public String crearPropietario(@RequestParam String documento,
                                   @RequestParam String nombre,
                                   @RequestParam String telefono,
                                   @RequestParam String correo,
                                   @RequestParam String direccion,
                                   RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("documento", documento);
        payload.put("nombre", nombre);
        payload.put("telefono", telefono);
        payload.put("correo", correo);
        payload.put("direccion", direccion);
        pacientesWebClient.crearPropietario(payload);
        ra.addFlashAttribute("mensajeExito", "Propietario registrado correctamente.");
        return "redirect:/recepcion/propietarios";
    }

    @GetMapping("/propietarios/{id}")
    public String detallePropietario(@PathVariable String id, Model model) {
        model.addAttribute("propietario", pacientesWebClient.obtenerPropietario(id));
        model.addAttribute("mascotas", pacientesWebClient.listarMascotas(null, id));
        model.addAttribute("todosPropietarios", pacientesWebClient.listarPropietarios(null));
        return "recepcion/propietario-detalle";
    }

    @PostMapping("/propietarios/{id}/editar")
    public String editarPropietario(@PathVariable String id,
                                    @RequestParam String documento,
                                    @RequestParam String nombre,
                                    @RequestParam String telefono,
                                    @RequestParam String correo,
                                    @RequestParam String direccion,
                                    RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("documento", documento);
        payload.put("nombre", nombre);
        payload.put("telefono", telefono);
        payload.put("correo", correo);
        payload.put("direccion", direccion);
        pacientesWebClient.editarPropietario(id, payload);
        ra.addFlashAttribute("mensajeExito", "Datos del propietario actualizados.");
        return "redirect:/recepcion/propietarios/" + id;
    }

    @GetMapping("/mascotas")
    public String listarMascotas(@RequestParam(required = false) String q,
                                 @RequestParam(required = false) String propietarioId,
                                 Model model) {
        model.addAttribute("q", q);
        model.addAttribute("propietarioId", propietarioId);
        model.addAttribute("mascotas", pacientesWebClient.listarMascotas(q, propietarioId));
        model.addAttribute("propietarios", pacientesWebClient.listarPropietarios(null));
        return "recepcion/mascotas";
    }

    @PostMapping("/mascotas")
    public String crearMascota(@RequestParam String propietarioId,
                               @RequestParam String nombre,
                               @RequestParam String especie,
                               @RequestParam String raza,
                               @RequestParam String sexo,
                               @RequestParam(required = false) String fechaNacimiento,
                               @RequestParam(defaultValue = "5.0") Double pesoKg,
                               @RequestParam(required = false) String alergiasTexto,
                               @RequestParam(required = false) String condicionesTexto,
                               RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("propietarioId", propietarioId);
        payload.put("nombre", nombre);
        payload.put("especie", especie);
        payload.put("raza", raza);
        payload.put("sexo", sexo);
        payload.put("fechaNacimiento", (fechaNacimiento != null && !fechaNacimiento.isBlank())
                ? fechaNacimiento : LocalDate.now().minusYears(1).toString());
        payload.put("pesoKg", pesoKg);
        payload.put("alergias", parsearListaComas(alergiasTexto));
        payload.put("condicionesCronicas", parsearListaComas(condicionesTexto));
        pacientesWebClient.crearMascota(payload);
        ra.addFlashAttribute("mensajeExito", "Mascota registrada correctamente.");
        return "redirect:/recepcion/mascotas";
    }

    @GetMapping("/mascotas/{id}")
    public String detalleMascota(@PathVariable String id, Model model) {
        Map<String, Object> mascota = pacientesWebClient.obtenerMascota(id);
        model.addAttribute("mascota", mascota);
        if (mascota.get("propietarioId") != null) {
            try {
                model.addAttribute("propietario", pacientesWebClient.obtenerPropietario(String.valueOf(mascota.get("propietarioId"))));
            } catch (Exception ignored) {
            }
        }
        model.addAttribute("todosPropietarios", pacientesWebClient.listarPropietarios(null));
        return "recepcion/mascota-detalle";
    }

    @PostMapping("/mascotas/{id}/editar")
    public String editarMascota(@PathVariable String id,
                                @RequestParam String propietarioId,
                                @RequestParam String nombre,
                                @RequestParam String especie,
                                @RequestParam String raza,
                                @RequestParam String sexo,
                                @RequestParam(required = false) String fechaNacimiento,
                                @RequestParam(defaultValue = "5.0") Double pesoKg,
                                @RequestParam(required = false) String alergiasTexto,
                                @RequestParam(required = false) String condicionesTexto,
                                RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("propietarioId", propietarioId);
        payload.put("nombre", nombre);
        payload.put("especie", especie);
        payload.put("raza", raza);
        payload.put("sexo", sexo);
        payload.put("fechaNacimiento", (fechaNacimiento != null && !fechaNacimiento.isBlank())
                ? fechaNacimiento : LocalDate.now().minusYears(1).toString());
        payload.put("pesoKg", pesoKg);
        payload.put("alergias", parsearListaComas(alergiasTexto));
        payload.put("condicionesCronicas", parsearListaComas(condicionesTexto));
        pacientesWebClient.editarMascota(id, payload);
        ra.addFlashAttribute("mensajeExito", "Ficha de la mascota actualizada.");
        return "redirect:/recepcion/mascotas/" + id;
    }

    @PostMapping("/mascotas/{id}/estado")
    public String cambiarEstadoMascota(@PathVariable String id,
                                       @RequestParam String estado,
                                       @RequestParam(required = false) String motivo,
                                       RedirectAttributes ra) {
        pacientesWebClient.cambiarEstadoMascota(id, estado, motivo);
        ra.addFlashAttribute("mensajeExito", "Estado de la mascota actualizado a " + estado + ".");
        return "redirect:/recepcion/mascotas/" + id;
    }

    @PostMapping("/mascotas/{id}/transferir")
    public String transferirMascota(@PathVariable String id,
                                    @RequestParam String nuevoPropietarioId,
                                    @RequestParam String motivo,
                                    RedirectAttributes ra) {
        pacientesWebClient.transferirMascota(id, nuevoPropietarioId, motivo);
        ra.addFlashAttribute("mensajeExito", "Propiedad de la mascota transferida exitosamente.");
        return "redirect:/recepcion/mascotas/" + id;
    }

    @GetMapping("/agenda")
    public String agenda(@RequestParam(required = false) String fecha,
                         @RequestParam(required = false) String veterinarioId,
                         @RequestParam(required = false) String estado,
                         Model model) {
        String fechaConsulta = (fecha != null && !fecha.isBlank()) ? fecha : LocalDate.now().toString();
        model.addAttribute("fecha", fechaConsulta);
        model.addAttribute("veterinarioId", veterinarioId);
        model.addAttribute("estado", estado);
        model.addAttribute("citas", agendaWebClient.listarCitas(fechaConsulta, veterinarioId, estado, null));
        model.addAttribute("mascotas", pacientesWebClient.listarMascotas(null, null));
        model.addAttribute("veterinarios", pacientesWebClient.listarUsuarios("VETERINARIO"));
        model.addAttribute("estilistas", pacientesWebClient.listarUsuarios("PELUQUERIA"));
        return "recepcion/agenda";
    }

    @PostMapping("/agenda/citas")
    public String agendarCita(@RequestParam String mascotaId,
                              @RequestParam String profesionalId,
                              @RequestParam String fecha,
                              @RequestParam String horaInicio,
                              @RequestParam String tipo,
                              @RequestParam String motivo,
                              RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("mascotaId", mascotaId);
        payload.put("veterinarioId", profesionalId);
        payload.put("fecha", fecha);
        payload.put("hora", horaInicio);
        payload.put("tipo", tipo);
        payload.put("motivo", motivo);

        agendaWebClient.agendarCita(payload);
        ra.addFlashAttribute("mensajeExito", "Cita agendada exitosamente.");
        return "redirect:/recepcion/agenda?fecha=" + fecha;
    }

    @PostMapping("/agenda/citas/{id}/reprogramar")
    public String reprogramarCita(@PathVariable String id,
                                  @RequestParam String nuevaFecha,
                                  @RequestParam String nuevaHoraInicio,
                                  @RequestParam(required = false) String nuevoVeterinarioId,
                                  RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("nuevaFecha", nuevaFecha);
        payload.put("nuevaHora", nuevaHoraInicio);
        if (nuevoVeterinarioId != null && !nuevoVeterinarioId.isBlank()) {
            payload.put("nuevoVeterinarioId", nuevoVeterinarioId);
        }
        agendaWebClient.reprogramarCita(id, payload);
        ra.addFlashAttribute("mensajeExito", "Cita reprogramada exitosamente.");
        return "redirect:/recepcion/agenda?fecha=" + nuevaFecha;
    }

    @PostMapping("/agenda/citas/{id}/cancelar")
    public String cancelarCita(@PathVariable String id,
                               @RequestParam String motivo,
                               @RequestParam(required = false) String fecha,
                               RedirectAttributes ra) {
        agendaWebClient.cancelarCita(id, motivo);
        ra.addFlashAttribute("mensajeExito", "Cita cancelada.");
        return "redirect:/recepcion/agenda" + (fecha != null ? "?fecha=" + fecha : "");
    }

    @PostMapping("/agenda/citas/{id}/llegada")
    public String registrarLlegada(@PathVariable String id,
                                   @RequestParam(required = false) String fecha,
                                   RedirectAttributes ra) {
        agendaWebClient.registrarLlegada(id);
        ra.addFlashAttribute("mensajeExito", "Llegada registrada (Check-in). Paciente en sala de espera.");
        return "redirect:/recepcion/agenda" + (fecha != null ? "?fecha=" + fecha : "");
    }

    @GetMapping("/alertas-vacunas")
    public String alertasVacunas(@RequestParam(defaultValue = "15") int dias, Model model) {
        model.addAttribute("dias", dias);
        model.addAttribute("alertas", historiaWebClient.listarAlertasVacunas(dias));
        return "recepcion/alertas-vacunas";
    }

    private List<String> parsearListaComas(String texto) {
        if (texto == null || texto.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(texto.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
