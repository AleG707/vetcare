package com.vetcare.web.controller;

import com.vetcare.web.client.AgendaWebClient;
import com.vetcare.web.client.FarmaciaWebClient;
import com.vetcare.web.client.HistoriaWebClient;
import com.vetcare.web.client.PacientesWebClient;
import com.vetcare.web.config.UsuarioSesion;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.time.LocalDate;
import java.util.*;

@Controller
@RequiredArgsConstructor
public class VeterinarioYClinicaWebController {

    private final AgendaWebClient agendaWebClient;
    private final HistoriaWebClient historiaWebClient;
    private final PacientesWebClient pacientesWebClient;
    private final FarmaciaWebClient farmaciaWebClient;

    @GetMapping("/veterinario/mi-agenda")
    public String miAgenda(@RequestParam(required = false) String fecha,
                           @RequestParam(required = false) String veterinarioId,
                           HttpSession session,
                           Model model) {
        String fechaConsulta = (fecha != null && !fecha.isBlank()) ? fecha : LocalDate.now().toString();
        UsuarioSesion sesion = obtenerSesion(session);
        String vetId = veterinarioId;
        if ((vetId == null || vetId.isBlank()) && sesion != null && "VETERINARIO".equals(sesion.rol().name())) {
            vetId = sesion.usuarioId();
        }
        model.addAttribute("fecha", fechaConsulta);
        model.addAttribute("veterinarioId", vetId);
        model.addAttribute("citas", agendaWebClient.listarCitas(fechaConsulta, vetId, null, null));
        return "veterinario/mi-agenda";
    }

    @GetMapping("/veterinario/atender/{citaId}")
    public String atenderCita(@PathVariable String citaId,
                              @RequestParam(defaultValue = "consulta") String tab,
                              Model model) {
        Map<String, Object> cita = agendaWebClient.obtenerCita(citaId);
        String mascotaId = String.valueOf(cita.get("mascotaId"));
        Map<String, Object> mascota = pacientesWebClient.obtenerMascota(mascotaId);
        Map<String, Object> historia = historiaWebClient.obtenerHistoriaPorMascota(mascotaId);

        Map<String, Object> consultaActual = buscarConsultaPorCita(historia, citaId);
        if (consultaActual == null) {
            String estadoCita = String.valueOf(cita.get("estado"));
            if ("CONFIRMADA".equals(estadoCita) || "PENDIENTE_CONFIRMACION".equals(estadoCita)) {
                try {
                    agendaWebClient.registrarLlegada(citaId);
                } catch (Exception ignored) {
                }
            }
            try {
                consultaActual = historiaWebClient.abrirConsulta(citaId);
                historia = historiaWebClient.obtenerHistoriaPorMascota(mascotaId);
                cita = agendaWebClient.obtenerCita(citaId);
            } catch (Exception ignored) {
            }
        }

        model.addAttribute("tab", tab);
        model.addAttribute("cita", cita);
        model.addAttribute("mascota", mascota);
        model.addAttribute("historia", historia);
        model.addAttribute("consultaActual", consultaActual);
        model.addAttribute("medicamentos", farmaciaWebClient.listarMedicamentos(null));
        model.addAttribute("esquemas", historiaWebClient.listarEsquemasVacunacion(String.valueOf(mascota.get("especie"))));
        model.addAttribute("cubiculos", List.of("C-01", "C-02", "C-03", "C-04", "C-05", "C-06"));
        return "veterinario/atender-consulta";
    }

    @PostMapping("/veterinario/consultas/{consultaId}/guardar")
    public String guardarConsulta(@PathVariable String consultaId,
                                  @RequestParam String citaId,
                                  @RequestParam(required = false) String anamnesis,
                                  @RequestParam(required = false) String examenFisico,
                                  @RequestParam String diagnostico,
                                  @RequestParam(required = false) String plan,
                                  RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("anamnesis", anamnesis != null ? anamnesis : "");
        payload.put("examenFisico", examenFisico != null ? examenFisico : "");
        payload.put("diagnostico", diagnostico);
        payload.put("plan", plan != null ? plan : "");
        historiaWebClient.actualizarConsulta(consultaId, payload);
        ra.addFlashAttribute("mensajeExito", "Datos clínicos de la consulta actualizados.");
        return "redirect:/veterinario/atender/" + citaId + "?tab=consulta";
    }

    @PostMapping("/veterinario/consultas/{consultaId}/cerrar")
    public String cerrarConsulta(@PathVariable String consultaId,
                                 @RequestParam String citaId,
                                 RedirectAttributes ra) {
        historiaWebClient.cerrarConsulta(consultaId);
        ra.addFlashAttribute("mensajeExito", "Consulta cerrada e inmutable. Pendiente de facturar en Caja.");
        return "redirect:/veterinario/atender/" + citaId + "?tab=consulta";
    }

    @PostMapping("/veterinario/consultas/{consultaId}/nota-aclaratoria")
    public String agregarNotaAclaratoria(@PathVariable String consultaId,
                                         @RequestParam(required = false) String citaId,
                                         @RequestParam(required = false) String mascotaId,
                                         @RequestParam String notaAclaratoria,
                                         RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("notaAclaratoria", notaAclaratoria);
        historiaWebClient.actualizarConsulta(consultaId, payload);
        ra.addFlashAttribute("mensajeExito", "Nota aclaratoria agregada a la consulta cerrada.");
        if (citaId != null && !citaId.isBlank()) {
            return "redirect:/veterinario/atender/" + citaId + "?tab=consulta";
        }
        return "redirect:/veterinario/historia/" + mascotaId;
    }

    @PostMapping("/veterinario/laboratorio/solicitar")
    public String solicitarOrdenLaboratorio(@RequestParam String consultaId,
                                            @RequestParam(required = false) String citaId,
                                            @RequestParam(required = false) String mascotaId,
                                            @RequestParam String examen,
                                            @RequestParam(defaultValue = "NORMAL") String prioridad,
                                            RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("examen", examen);
        payload.put("prioridad", prioridad);
        historiaWebClient.crearOrdenLaboratorio(consultaId, payload);
        ra.addFlashAttribute("mensajeExito", "Orden de laboratorio solicitada.");
        if (citaId != null && !citaId.isBlank()) {
            return "redirect:/veterinario/atender/" + citaId + "?tab=laboratorio";
        }
        return "redirect:/veterinario/historia/" + mascotaId;
    }

    @PostMapping("/veterinario/formulas/emitir")
    public String emitirFormula(@RequestParam String consultaId,
                                @RequestParam(required = false) String citaId,
                                @RequestParam(required = false) String mascotaId,
                                @RequestParam String medicamentoId,
                                @RequestParam String dosis,
                                @RequestParam String frecuencia,
                                @RequestParam(defaultValue = "5") int duracionDias,
                                @RequestParam(defaultValue = "1") int cantidad,
                                @RequestParam(required = false) String observaciones,
                                @RequestParam(defaultValue = "false") boolean confirmarAlergia,
                                RedirectAttributes ra) {
        Map<String, Object> med = farmaciaWebClient.obtenerMedicamento(medicamentoId);
        Map<String, Object> item = new HashMap<>();
        item.put("medicamentoId", medicamentoId);
        item.put("nombre", String.valueOf(med.get("nombre")));
        item.put("dosis", dosis);
        item.put("frecuencia", frecuencia);
        item.put("duracionDias", duracionDias);
        item.put("cantidad", cantidad);

        Map<String, Object> payload = new HashMap<>();
        payload.put("items", List.of(item));
        payload.put("vigenciaDias", 30);
        payload.put("confirmarAlergia", confirmarAlergia);
        payload.put("observaciones", observaciones != null ? observaciones : "");
        payload.put("publicado", Boolean.TRUE);

        historiaWebClient.emitirFormula(consultaId, payload);
        ra.addFlashAttribute("mensajeExito", "Fórmula médica emitida con vigencia de 30 días (RN-02).");
        if (citaId != null && !citaId.isBlank()) {
            return "redirect:/veterinario/atender/" + citaId + "?tab=formula";
        }
        return "redirect:/veterinario/historia/" + mascotaId;
    }

    @PostMapping("/veterinario/vacunas/aplicar")
    public String aplicarVacuna(@RequestParam String mascotaId,
                                @RequestParam(required = false) String citaId,
                                @RequestParam String vacuna,
                                @RequestParam(defaultValue = "1") int dosis,
                                @RequestParam String lote,
                                RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("vacuna", vacuna);
        payload.put("dosis", dosis);
        payload.put("lote", lote);
        payload.put("fechaAplicacion", LocalDate.now().toString());

        historiaWebClient.aplicarVacuna(mascotaId, payload);
        ra.addFlashAttribute("mensajeExito", "Vacuna aplicada y próxima dosis calculada automáticamente (RN-01).");
        if (citaId != null && !citaId.isBlank()) {
            return "redirect:/veterinario/atender/" + citaId + "?tab=vacunacion";
        }
        return "redirect:/veterinario/historia/" + mascotaId;
    }

    @PostMapping("/veterinario/hospitalizaciones/ingresar")
    public String hospitalizar(@RequestParam String mascotaId,
                               @RequestParam(required = false) String citaId,
                               @RequestParam String cubiculo,
                               @RequestParam String motivo,
                               RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("mascotaId", mascotaId);
        payload.put("cubiculo", cubiculo);
        payload.put("motivo", motivo);

        historiaWebClient.hospitalizar(payload);
        ra.addFlashAttribute("mensajeExito", "Paciente ingresado a hospitalización en cubículo " + cubiculo + ".");
        if (citaId != null && !citaId.isBlank()) {
            return "redirect:/veterinario/atender/" + citaId + "?tab=hospitalizacion";
        }
        return "redirect:/veterinario/historia/" + mascotaId;
    }

    @GetMapping("/veterinario/historia/{mascotaId}")
    public String verHistoriaClinica(@PathVariable String mascotaId, Model model) {
        Map<String, Object> mascota = pacientesWebClient.obtenerMascota(mascotaId);
        Map<String, Object> historia = historiaWebClient.obtenerHistoriaPorMascota(mascotaId);
        model.addAttribute("mascota", mascota);
        model.addAttribute("historia", historia);
        return "veterinario/historia-clinica";
    }

    @PostMapping("/veterinario/historia/{mascotaId}/adjuntos")
    public String subirAdjunto(@PathVariable String mascotaId,
                               @RequestParam(required = false) String consultaId,
                               @RequestParam(required = false) String citaId,
                               @RequestParam String descripcion,
                               @RequestParam MultipartFile archivo,
                               RedirectAttributes ra) throws IOException {
        historiaWebClient.subirAdjunto(mascotaId, consultaId, descripcion, archivo);
        ra.addFlashAttribute("mensajeExito", "Adjunto clínico cargado exitosamente (<= 5 MB).");
        if (citaId != null && !citaId.isBlank()) {
            return "redirect:/veterinario/atender/" + citaId + "?tab=adjuntos";
        }
        return "redirect:/veterinario/historia/" + mascotaId;
    }

    @GetMapping("/veterinario/esquemas-vacunacion")
    public String listarEsquemas(@RequestParam(required = false) String especie, Model model) {
        model.addAttribute("especie", especie);
        model.addAttribute("esquemas", historiaWebClient.listarEsquemasVacunacion(especie));
        return "veterinario/esquemas-vacunacion";
    }

    @PostMapping("/veterinario/esquemas-vacunacion")
    public String guardarEsquema(@RequestParam String especie,
                                 @RequestParam String vacuna,
                                 @RequestParam int numeroDosis,
                                 @RequestParam int intervaloDias,
                                 RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("especie", especie);
        payload.put("vacuna", vacuna);
        payload.put("numeroDosis", numeroDosis);
        payload.put("intervaloDias", intervaloDias);
        historiaWebClient.guardarEsquemaVacunacion(payload);
        ra.addFlashAttribute("mensajeExito", "Esquema de vacunación configurado (RN-01).");
        return "redirect:/veterinario/esquemas-vacunacion";
    }

    @GetMapping("/auxiliar/signos-vitales")
    public String vistaSignosVitales(Model model) {
        model.addAttribute("consultasAbiertas", historiaWebClient.listarConsultas("ABIERTA", null));
        model.addAttribute("citasEnEspera", agendaWebClient.listarCitas(LocalDate.now().toString(), null, "EN_ESPERA", null));
        return "auxiliar/signos-vitales";
    }

    @PostMapping("/auxiliar/signos-vitales")
    public String registrarSignosVitales(@RequestParam(required = false) String consultaId,
                                         @RequestParam(required = false) String citaId,
                                         @RequestParam Double pesoKg,
                                         @RequestParam Double temperatura,
                                         @RequestParam(defaultValue = "90") Integer frecuenciaCardiaca,
                                         @RequestParam(defaultValue = "24") Integer frecuenciaRespiratoria,
                                         RedirectAttributes ra) {
        String idConsulta = consultaId;
        if ((idConsulta == null || idConsulta.isBlank()) && citaId != null && !citaId.isBlank()) {
            Map<String, Object> c = historiaWebClient.abrirConsulta(citaId);
            idConsulta = String.valueOf(c.get("id"));
        }
        Map<String, Object> payload = new HashMap<>();
        payload.put("pesoKg", pesoKg);
        payload.put("temperatura", temperatura);
        payload.put("frecuenciaCardiaca", frecuenciaCardiaca);
        payload.put("frecuenciaRespiratoria", frecuenciaRespiratoria);

        historiaWebClient.registrarSignosVitales(idConsulta, payload);
        ra.addFlashAttribute("mensajeExito", "Signos vitales registrados correctamente.");
        if (citaId != null && !citaId.isBlank()) {
            return "redirect:/veterinario/atender/" + citaId + "?tab=consulta";
        }
        return "redirect:/auxiliar/signos-vitales";
    }

    @GetMapping("/auxiliar/hospitalizados")
    public String hospitalizados(Model model) {
        model.addAttribute("hospitalizaciones", historiaWebClient.listarHospitalizacionesActivas());
        return "auxiliar/hospitalizados";
    }

    @PostMapping("/auxiliar/hospitalizados/{hospId}/evolucion")
    public String registrarEvolucion(@PathVariable String hospId,
                                     @RequestParam(defaultValue = "38.5") Double temperatura,
                                     @RequestParam(required = false) String signos,
                                     @RequestParam(required = false) String medicamentosAdministrados,
                                     @RequestParam String observaciones,
                                     RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("temperatura", temperatura);
        payload.put("signos", signos != null ? signos : "FC 90 lpm / FR 24 rpm");
        payload.put("medicamentosAdministrados", medicamentosAdministrados != null ? medicamentosAdministrados : "");
        payload.put("observaciones", observaciones);
        historiaWebClient.registrarEvolucionHospitalizacion(hospId, payload);
        ra.addFlashAttribute("mensajeExito", "Evolución hospitalaria registrada.");
        return "redirect:/auxiliar/hospitalizados";
    }

    @PostMapping("/auxiliar/hospitalizados/{hospId}/alta")
    public String darAltaHospitalizacion(@PathVariable String hospId,
                                         @RequestParam String observacionesAlta,
                                         RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("observacionesAlta", observacionesAlta);
        historiaWebClient.darAltaHospitalizacion(hospId, payload);
        ra.addFlashAttribute("mensajeExito", "Alta hospitalaria registrada y cubículo liberado.");
        return "redirect:/auxiliar/hospitalizados";
    }

    @GetMapping("/laboratorio/ordenes")
    public String listarOrdenesLaboratorio(@RequestParam(required = false) String estado, Model model) {
        model.addAttribute("estado", estado);
        model.addAttribute("ordenes", historiaWebClient.listarOrdenesLaboratorio(estado));
        return "laboratorio/ordenes";
    }

    @PostMapping("/laboratorio/ordenes/{ordenId}/resultado")
    public String registrarResultadoLaboratorio(@PathVariable String ordenId,
                                                @RequestParam String resultado,
                                                @RequestParam(defaultValue = "true") boolean publicado,
                                                RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("resultado", resultado);
        payload.put("publicado", publicado);
        historiaWebClient.registrarResultadoLaboratorio(ordenId, payload);
        ra.addFlashAttribute("mensajeExito", "Resultado de laboratorio registrado y orden completada.");
        return "redirect:/laboratorio/ordenes";
    }

    private UsuarioSesion obtenerSesion(HttpSession session) {
        if (session == null) return null;
        Object obj = session.getAttribute(UsuarioSesion.SESSION_ATTR);
        return (obj instanceof UsuarioSesion s) ? s : null;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> buscarConsultaPorCita(Map<String, Object> historia, String citaId) {
        if (historia == null || !(historia.get("consultas") instanceof List<?> consultas)) {
            return null;
        }
        for (Object obj : consultas) {
            if (obj instanceof Map<?, ?> map) {
                if (citaId.equals(String.valueOf(map.get("citaId")))) {
                    return (Map<String, Object>) map;
                }
            }
        }
        return null;
    }
}
