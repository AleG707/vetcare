package com.vetcare.web.controller;

import com.vetcare.web.client.*;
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
public class CajaPortalProveedorAdminWebController {

    private final FacturacionWebClient facturacionWebClient;
    private final PacientesWebClient pacientesWebClient;
    private final AgendaWebClient agendaWebClient;
    private final HistoriaWebClient historiaWebClient;
    private final FarmaciaWebClient farmaciaWebClient;

    // ==================== CAJA ====================

    @GetMapping("/caja/facturar")
    public String vistaFacturar(@RequestParam(required = false) String mascotaId, Model model) {
        List<Map<String, Object>> mascotas = pacientesWebClient.listarMascotas(null, null);
        model.addAttribute("mascotas", mascotas);
        model.addAttribute("tarifas", facturacionWebClient.listarTarifas());
        String idSeleccionado = (mascotaId != null && !mascotaId.isBlank())
                ? mascotaId
                : (!mascotas.isEmpty() ? String.valueOf(mascotas.get(0).get("id")) : null);
        model.addAttribute("mascotaId", idSeleccionado);
        if (idSeleccionado != null) {
            try {
                model.addAttribute("mascotaSeleccionada", pacientesWebClient.obtenerMascota(idSeleccionado));
                model.addAttribute("itemsPendientes", facturacionWebClient.obtenerItemsPendientesMascota(idSeleccionado));
            } catch (Exception ignored) {
            }
        }
        return "caja/facturar";
    }

    @PostMapping("/caja/facturar")
    public String emitirFactura(@RequestParam String mascotaId,
                                @RequestParam(required = false) BigDecimal descuentoPct,
                                RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("mascotaId", mascotaId);
        if (descuentoPct != null && descuentoPct.compareTo(BigDecimal.ZERO) > 0) {
            payload.put("descuentoPct", descuentoPct);
        }

        Map<String, Object> facturaCreada = facturacionWebClient.emitirFactura(payload);
        ra.addFlashAttribute("mensajeExito", "Factura consolidada emitida exitosamente.");
        return "redirect:/caja/facturas/" + facturaCreada.get("id");
    }

    @GetMapping("/caja/facturas")
    public String listarFacturas(@RequestParam(required = false) String estado,
                                 @RequestParam(required = false) String mascotaId,
                                 Model model) {
        model.addAttribute("estado", estado);
        model.addAttribute("mascotaId", mascotaId);
        model.addAttribute("facturas", facturacionWebClient.listarFacturas(mascotaId, estado));
        return "caja/facturas";
    }

    @GetMapping("/caja/facturas/{id}")
    public String detalleFactura(@PathVariable String id, Model model) {
        model.addAttribute("factura", facturacionWebClient.obtenerFactura(id));
        return "caja/factura-detalle";
    }

    @PostMapping("/caja/facturas/{id}/descuento")
    public String aplicarDescuento(@PathVariable String id,
                                   @RequestParam BigDecimal descuentoPct,
                                   RedirectAttributes ra) {
        facturacionWebClient.aplicarDescuento(id, descuentoPct);
        ra.addFlashAttribute("mensajeExito", "Descuento recalculado en la factura.");
        return "redirect:/caja/facturas/" + id;
    }

    @PostMapping("/caja/facturas/{id}/pagos")
    public String registrarPago(@PathVariable String id,
                                @RequestParam String medio,
                                @RequestParam BigDecimal valor,
                                RedirectAttributes ra) {
        facturacionWebClient.registrarPago(id, medio, valor);
        ra.addFlashAttribute("mensajeExito", "Pago registrado exitosamente.");
        return "redirect:/caja/facturas/" + id;
    }

    @PostMapping("/caja/facturas/{id}/anular")
    public String anularFactura(@PathVariable String id,
                                @RequestParam String motivo,
                                RedirectAttributes ra) {
        facturacionWebClient.anularFactura(id, motivo);
        ra.addFlashAttribute("mensajeExito", "Factura anulada. Los ítems volvieron a quedar pendientes de facturación.");
        return "redirect:/caja/facturas/" + id;
    }

    @PostMapping("/caja/facturas/{id}/enviar")
    public String enviarFacturaCorreo(@PathVariable String id, RedirectAttributes ra) {
        facturacionWebClient.enviarFacturaPorCorreo(id);
        ra.addFlashAttribute("mensajeExito", "Factura enviada al correo del propietario.");
        return "redirect:/caja/facturas/" + id;
    }

    @GetMapping("/caja/apertura-cierre")
    public String aperturaCierreCaja(Model model) {
        List<Map<String, Object>> cajas = facturacionWebClient.listarCajas();
        model.addAttribute("cajas", cajas);
        Map<String, Object> cajaAbierta = cajas.stream()
                .filter(c -> Boolean.TRUE.equals(c.get("abierta")))
                .findFirst().orElse(null);
        model.addAttribute("cajaAbierta", cajaAbierta);
        return "caja/apertura-cierre";
    }

    @PostMapping("/caja/abrir")
    public String abrirCaja(@RequestParam BigDecimal montoInicial,
                            RedirectAttributes ra) {
        facturacionWebClient.abrirCaja(montoInicial);
        ra.addFlashAttribute("mensajeExito", "Caja del turno abierta correctamente.");
        return "redirect:/caja/apertura-cierre";
    }

    @PostMapping("/caja/cerrar")
    public String cerrarCaja(@RequestParam BigDecimal montoContado,
                             RedirectAttributes ra) {
        facturacionWebClient.cerrarCaja(montoContado);
        ra.addFlashAttribute("mensajeExito", "Cierre y arqueo de caja registrados.");
        return "redirect:/caja/apertura-cierre";
    }

    // ==================== PORTAL PROPIETARIO ====================

    @GetMapping("/portal/mi-panel")
    public String miPanelPortal(Model model) {
        model.addAttribute("panel", facturacionSafePanel());
        model.addAttribute("misCitas", agendaWebClient.misCitasPortal());
        return "portal/mi-panel";
    }

    private Map<String, Object> facturacionSafePanel() {
        try {
            return pacientesWebClient.miPanelPortal();
        } catch (Exception e) {
            return Map.of("mascotas", pacientesWebClient.misMascotasPortal(),
                    "proximasCitas", List.of(), "vacunasPendientes", List.of());
        }
    }

    @GetMapping("/portal/mascota/{id}/carne")
    public String carneVacunasPortal(@PathVariable String id, Model model) {
        model.addAttribute("mascota", pacientesWebClient.obtenerMascota(id));
        model.addAttribute("vacunas", historiaWebClient.obtenerCarnePortal(id));
        return "portal/carne-vacunas";
    }

    @GetMapping("/portal/solicitar-cita")
    public String vistaSolicitarCita(Model model) {
        model.addAttribute("mascotas", pacientesWebClient.misMascotasPortal());
        model.addAttribute("misCitas", agendaWebClient.misCitasPortal());
        model.addAttribute("veterinarios", pacientesWebClient.listarUsuarios("VETERINARIO"));
        model.addAttribute("fechaMinima", LocalDate.now().toString());
        return "portal/solicitar-cita";
    }

    @PostMapping("/portal/solicitar-cita")
    public String solicitarCitaPortal(@RequestParam String mascotaId,
                                      @RequestParam(defaultValue = "V-01") String veterinarioId,
                                      @RequestParam String fecha,
                                      @RequestParam String hora,
                                      @RequestParam String tipo,
                                      @RequestParam String motivo,
                                      RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("mascotaId", mascotaId);
        payload.put("veterinarioId", "PELUQUERIA".equals(tipo) ? "PELUQUERIA" : veterinarioId);
        payload.put("fecha", fecha);
        payload.put("hora", hora);
        payload.put("tipo", tipo);
        payload.put("motivo", motivo);

        agendaWebClient.solicitarCitaPortal(payload);
        ra.addFlashAttribute("mensajeExito", "Solicitud de cita registrada exitosamente.");
        return "redirect:/portal/solicitar-cita";
    }

    @GetMapping("/portal/mascota/{id}/documentos")
    public String documentosMascotaPortal(@PathVariable String id, Model model) {
        model.addAttribute("mascota", pacientesWebClient.obtenerMascota(id));
        model.addAttribute("documentos", historiaWebClient.obtenerDocumentosPortal(id));
        return "portal/documentos";
    }

    @GetMapping("/portal/mis-facturas")
    public String misFacturasPortal(Model model) {
        model.addAttribute("facturas", facturacionWebClient.misFacturasPortal());
        return "portal/mis-facturas";
    }

    // ==================== PORTAL PROVEEDOR ====================

    @GetMapping("/proveedor/mis-ordenes")
    public String misOrdenesProveedor(Model model) {
        model.addAttribute("ordenes", farmaciaWebClient.listarMisOrdenesProveedor());
        return "proveedor/mis-ordenes";
    }

    @PostMapping("/proveedor/ordenes/{id}/confirmar")
    public String confirmarOrdenProveedor(@PathVariable String id,
                                          @RequestParam String fechaEntregaEstimada,
                                          RedirectAttributes ra) {
        farmaciaWebClient.confirmarOrdenProveedor(id, fechaEntregaEstimada);
        ra.addFlashAttribute("mensajeExito", "Orden de compra confirmada con fecha estimada de entrega " + fechaEntregaEstimada + ".");
        return "redirect:/proveedor/mis-ordenes";
    }

    // ==================== ADMINISTRACIÓN ====================

    @GetMapping("/admin/tablero")
    public String tableroAdmin(@RequestParam(required = false) String desde,
                               @RequestParam(required = false) String hasta,
                               Model model) {
        String fechaDesde = (desde != null && !desde.isBlank()) ? desde : LocalDate.now().minusDays(30).toString();
        String fechaHasta = (hasta != null && !hasta.isBlank()) ? hasta : LocalDate.now().plusDays(7).toString();
        model.addAttribute("desde", fechaDesde);
        model.addAttribute("hasta", fechaHasta);
        model.addAttribute("tablero", facturacionWebClient.obtenerTableroAdmin(fechaDesde, fechaHasta));
        model.addAttribute("reporteCitas", agendaWebClient.reporteCitas(fechaDesde, fechaHasta));
        model.addAttribute("reporteClinico", historiaWebClient.reporteClinico(fechaDesde, fechaHasta));
        model.addAttribute("reporteFarmacia", farmaciaWebClient.reporteFarmacia(fechaDesde, fechaHasta));
        return "admin/tablero";
    }

    @GetMapping("/admin/usuarios")
    public String usuariosAdmin(@RequestParam(required = false) String rol, Model model) {
        model.addAttribute("rol", rol);
        model.addAttribute("usuarios", pacientesWebClient.listarUsuarios(rol));
        model.addAttribute("propietarios", pacientesWebClient.listarPropietarios(null));
        model.addAttribute("proveedores", farmaciaWebClient.listarProveedores());
        return "admin/usuarios";
    }

    @PostMapping("/admin/usuarios")
    public String crearUsuario(@RequestParam String nombre,
                               @RequestParam String correo,
                               @RequestParam String contrasena,
                               @RequestParam String rol,
                               @RequestParam(required = false) String propietarioId,
                               @RequestParam(required = false) String proveedorId,
                               RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("nombre", nombre);
        payload.put("correo", correo);
        payload.put("contrasena", contrasena);
        payload.put("rol", rol);
        if (propietarioId != null && !propietarioId.isBlank()) payload.put("propietarioId", propietarioId);
        if (proveedorId != null && !proveedorId.isBlank()) payload.put("proveedorId", proveedorId);
        pacientesWebClient.crearUsuario(payload);
        ra.addFlashAttribute("mensajeExito", "Usuario creado exitosamente.");
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/admin/usuarios/{id}/estado")
    public String cambiarEstadoUsuario(@PathVariable String id,
                                       @RequestParam boolean activo,
                                       RedirectAttributes ra) {
        pacientesWebClient.cambiarEstadoUsuario(id, activo);
        ra.addFlashAttribute("mensajeExito", "Estado del usuario actualizado.");
        return "redirect:/admin/usuarios";
    }

    @GetMapping("/admin/horarios")
    public String horariosAdmin(Model model) {
        model.addAttribute("horarios", agendaWebClient.listarHorarios());
        model.addAttribute("veterinarios", pacientesWebClient.listarUsuarios("VETERINARIO"));
        model.addAttribute("estilistas", pacientesWebClient.listarUsuarios("PELUQUERIA"));
        return "admin/horarios";
    }

    @PostMapping("/admin/horarios")
    public String configurarHorario(@RequestParam String veterinarioId,
                                    @RequestParam String veterinarioNombre,
                                    @RequestParam(required = false) List<String> diasSemana,
                                    @RequestParam String horaInicio,
                                    @RequestParam String horaFin,
                                    @RequestParam(defaultValue = "30") int duracionCitaMin,
                                    @RequestParam(defaultValue = "8") int cuposDiarios,
                                    @RequestParam(defaultValue = "CONSULTA_GENERAL") String tipo,
                                    RedirectAttributes ra) {
        List<String> dias = (diasSemana != null && !diasSemana.isEmpty())
                ? diasSemana
                : List.of("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY");
        Map<String, Object> payload = new HashMap<>();
        payload.put("veterinarioNombre", veterinarioNombre);
        payload.put("diasSemana", dias);
        payload.put("horaInicio", horaInicio);
        payload.put("horaFin", horaFin);
        payload.put("duracionCitaMin", duracionCitaMin);
        payload.put("cuposDiarios", cuposDiarios);
        payload.put("tipo", tipo);
        agendaWebClient.configurarHorario(veterinarioId, payload);
        ra.addFlashAttribute("mensajeExito", "Horario y cupos diarios configurados exitosamente (RN-03).");
        return "redirect:/admin/horarios";
    }

    @GetMapping("/admin/tarifas")
    public String tarifasAdmin(Model model) {
        model.addAttribute("tarifas", facturacionWebClient.listarTarifas());
        return "admin/tarifas";
    }

    @PostMapping("/admin/tarifas/{id}/editar")
    public String editarTarifa(@PathVariable String id,
                               @RequestParam BigDecimal precio,
                               @RequestParam String descripcion,
                               @RequestParam(defaultValue = "19.0") BigDecimal ivaPct,
                               RedirectAttributes ra) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("precio", precio);
        payload.put("descripcion", descripcion);
        payload.put("ivaPct", ivaPct);
        facturacionWebClient.actualizarTarifa(id, payload);
        ra.addFlashAttribute("mensajeExito", "Tarifa actualizada y registrada en historial de cambios.");
        return "redirect:/admin/tarifas";
    }
}
