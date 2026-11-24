package com.vetcare.web.controller;

import com.vetcare.web.client.AgendaWebClient;
import com.vetcare.web.client.FarmaciaWebClient;
import com.vetcare.web.client.HistoriaWebClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Controller
@RequiredArgsConstructor
public class FarmaciaYPeluqueriaWebController {

    private final FarmaciaWebClient farmaciaWebClient;
    private final HistoriaWebClient historiaWebClient;
    private final AgendaWebClient agendaWebClient;

    @GetMapping("/farmacia/inventario")
    public String inventario(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("q", q);
        model.addAttribute("medicamentos", farmaciaWebClient.listarMedicamentos(q));
        return "farmacia/inventario";
    }

    @PostMapping("/farmacia/medicamentos")
    public String crearMedicamento(@RequestParam String codigo,
                                   @RequestParam String nombre,
                                   @RequestParam String presentacion,
                                   @RequestParam BigDecimal precio,
                                   @RequestParam(defaultValue = "10") int stockMinimo,
                                   RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("codigo", codigo);
        payload.put("nombre", nombre);
        payload.put("presentacion", presentacion);
        payload.put("precio", precio);
        payload.put("stockMinimo", stockMinimo);
        farmaciaWebClient.crearMedicamento(payload);
        ra.addFlashAttribute("mensajeExito", "Medicamento registrado en el catálogo.");
        return "redirect:/farmacia/inventario";
    }

    @PostMapping("/farmacia/medicamentos/{id}/lotes")
    public String ingresarLote(@PathVariable String id,
                               @RequestParam String numeroLote,
                               @RequestParam int cantidad,
                               @RequestParam String fechaVencimiento,
                               RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("numeroLote", numeroLote);
        payload.put("cantidad", cantidad);
        payload.put("fechaVencimiento", fechaVencimiento);
        farmaciaWebClient.ingresarLote(id, payload);
        ra.addFlashAttribute("mensajeExito", "Lote registrado e inventario actualizado (RN-04).");
        return "redirect:/farmacia/kardex/" + id;
    }

    @GetMapping("/farmacia/lotes-por-vencer")
    public String lotesPorVencer(@RequestParam(defaultValue = "30") int dias, Model model) {
        model.addAttribute("dias", dias);
        model.addAttribute("alertasStock", farmaciaWebClient.listarAlertasStock());
        model.addAttribute("lotesPorVencer", farmaciaWebClient.listarLotesPorVencer(dias));
        return "farmacia/lotes-por-vencer";
    }

    @GetMapping("/farmacia/kardex/{medicamentoId}")
    public String kardex(@PathVariable String medicamentoId, Model model) {
        Map<String, Object> med = farmaciaWebClient.obtenerMedicamento(medicamentoId);
        model.addAttribute("medicamento", med);
        model.addAttribute("lotes", med.get("lotes"));
        model.addAttribute("movimientos", farmaciaWebClient.obtenerKardex(medicamentoId));
        return "farmacia/kardex";
    }

    @GetMapping("/farmacia/despachar")
    public String vistaDespachar(@RequestParam(required = false) String formulaId, Model model) {
        model.addAttribute("formulas", historiaWebClient.listarFormulas());
        model.addAttribute("despachos", farmaciaWebClient.listarDespachos());
        if (formulaId != null && !formulaId.isBlank()) {
            try {
                model.addAttribute("formulaSeleccionada", historiaWebClient.consultarVigenciaFormula(formulaId));
            } catch (Exception ignored) {
            }
        }
        return "farmacia/despachar";
    }

    @PostMapping("/farmacia/despachar")
    public String despacharFormula(@RequestParam String formulaId,
                                   RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("formulaId", formulaId);
        farmaciaWebClient.despacharFormula(payload);
        ra.addFlashAttribute("mensajeExito", "Fórmula médica despachada con descuento FEFO por lote (RN-02 y RN-04).");
        return "redirect:/farmacia/despachar";
    }

    @GetMapping("/farmacia/proveedores")
    public String proveedoresYCompras(Model model) {
        model.addAttribute("proveedores", farmaciaWebClient.listarProveedores());
        model.addAttribute("ordenes", farmaciaWebClient.listarOrdenesCompra());
        model.addAttribute("medicamentos", farmaciaWebClient.listarMedicamentos(null));
        return "farmacia/proveedores";
    }

    @PostMapping("/farmacia/proveedores")
    public String crearProveedor(@RequestParam String nit,
                                 @RequestParam String nombre,
                                 @RequestParam String contacto,
                                 @RequestParam(required = false) String telefono,
                                 @RequestParam(required = false) String correo,
                                 RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("nit", nit);
        payload.put("nombre", nombre);
        payload.put("contacto", contacto);
        payload.put("telefono", telefono != null ? telefono : "");
        payload.put("correo", correo != null ? correo : "");
        farmaciaWebClient.crearProveedor(payload);
        ra.addFlashAttribute("mensajeExito", "Proveedor registrado correctamente.");
        return "redirect:/farmacia/proveedores";
    }

    @PostMapping("/farmacia/ordenes-compra")
    public String crearOrdenCompra(@RequestParam String proveedorId,
                                   @RequestParam(required = false) String medicamentoId,
                                   @RequestParam(defaultValue = "20") int cantidadSolicitada,
                                   RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("proveedorId", proveedorId);
        if (medicamentoId != null && !medicamentoId.isBlank()) {
            payload.put("items", List.of(Map.of(
                    "medicamentoId", medicamentoId,
                    "cantidadSolicitada", cantidadSolicitada
            )));
        }
        farmaciaWebClient.crearOrdenCompra(payload);
        ra.addFlashAttribute("mensajeExito", "Orden de compra generada y enviada al proveedor.");
        return "redirect:/farmacia/proveedores";
    }

    @PostMapping("/farmacia/ordenes-compra/{id}/recibir")
    public String recibirOrdenCompra(@PathVariable String id,
                                     @RequestParam String medicamentoId,
                                     @RequestParam String numeroLote,
                                     @RequestParam int cantidad,
                                     @RequestParam String fechaVencimiento,
                                     RedirectAttributes ra) {
        Map<String, Object> lote = new HashMap<>();
        lote.put("medicamentoId", medicamentoId);
        lote.put("numeroLote", numeroLote);
        lote.put("cantidad", cantidad);
        lote.put("fechaVencimiento", fechaVencimiento);

        Map<String, Object> payload = new HashMap<>();
        payload.put("items", List.of(lote));
        farmaciaWebClient.recibirOrdenCompra(id, payload);
        ra.addFlashAttribute("mensajeExito", "Mercancía recibida y lotes ingresados al inventario (RN-04).");
        return "redirect:/farmacia/proveedores";
    }

    @GetMapping("/peluqueria/agenda")
    public String agendaPeluqueria(@RequestParam(required = false) String fecha, Model model) {
        String fechaConsulta = (fecha != null && !fecha.isBlank()) ? fecha : LocalDate.now().toString();
        model.addAttribute("fecha", fechaConsulta);
        model.addAttribute("citas", agendaWebClient.listarCitas(fechaConsulta, null, null, "PELUQUERIA"));
        return "peluqueria/agenda";
    }

    @PostMapping("/peluqueria/citas/{id}/llegada")
    public String registrarLlegadaPeluqueria(@PathVariable String id,
                                             @RequestParam(required = false) String fecha,
                                             RedirectAttributes ra) {
        agendaWebClient.registrarLlegada(id);
        ra.addFlashAttribute("mensajeExito", "Llegada de mascota registrada en Peluquería.");
        return "redirect:/peluqueria/agenda" + (fecha != null ? "?fecha=" + fecha : "");
    }

    @PostMapping("/peluqueria/citas/{id}/finalizar")
    public String finalizarPeluqueria(@PathVariable String id,
                                      @RequestParam String observaciones,
                                      @RequestParam(required = false) String fecha,
                                      RedirectAttributes ra) {
        agendaWebClient.finalizarPeluqueria(id, observaciones);
        ra.addFlashAttribute("mensajeExito", "Servicio de peluquería finalizado y enviado a facturación.");
        return "redirect:/peluqueria/agenda" + (fecha != null ? "?fecha=" + fecha : "");
    }
}
