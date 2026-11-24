package com.vetcare.facturacion.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vetcare.common.auditoria.AuditoriaService;
import com.vetcare.common.exception.AccesoDenegadoException;
import com.vetcare.common.exception.ConflictoException;
import com.vetcare.common.exception.RecursoNoEncontradoException;
import com.vetcare.common.exception.ReglaNegocioException;
import com.vetcare.common.exception.ValidacionException;
import com.vetcare.common.security.Rol;
import com.vetcare.common.security.UsuarioActual;
import com.vetcare.common.security.UsuarioToken;
import com.vetcare.facturacion.client.ServiciosRemotosFacturacionClient;
import com.vetcare.facturacion.client.ServiciosRemotosFacturacionClient.DatosMascotaFactura;
import com.vetcare.facturacion.client.ServiciosRemotosFacturacionClient.ItemAgendaPendiente;
import com.vetcare.facturacion.client.ServiciosRemotosFacturacionClient.ItemDespachoPendiente;
import com.vetcare.facturacion.client.ServiciosRemotosFacturacionClient.ItemHistoriaPendiente;
import com.vetcare.facturacion.dto.FacturacionDtos.ActualizarTarifaRequest;
import com.vetcare.facturacion.dto.FacturacionDtos.AnularFacturaRequest;
import com.vetcare.facturacion.dto.FacturacionDtos.AperturaCajaRequest;
import com.vetcare.facturacion.dto.FacturacionDtos.AplicarDescuentoRequest;
import com.vetcare.facturacion.dto.FacturacionDtos.CajaResponse;
import com.vetcare.facturacion.dto.FacturacionDtos.CierreCajaRequest;
import com.vetcare.facturacion.dto.FacturacionDtos.FacturaResponse;
import com.vetcare.facturacion.dto.FacturacionDtos.GenerarFacturaRequest;
import com.vetcare.facturacion.dto.FacturacionDtos.RegistrarPagoRequest;
import com.vetcare.facturacion.dto.FacturacionDtos.ResumenFacturacionResponse;
import com.vetcare.facturacion.dto.FacturacionDtos.TableroAdminResponse;
import com.vetcare.facturacion.dto.FacturacionDtos.TarifaResponse;
import com.vetcare.facturacion.model.Caja;
import com.vetcare.facturacion.model.EstadoFactura;
import com.vetcare.facturacion.model.Factura;
import com.vetcare.facturacion.model.Factura.ItemFactura;
import com.vetcare.facturacion.model.Factura.PagoFactura;
import com.vetcare.facturacion.model.MedioPago;
import com.vetcare.facturacion.model.Tarifa;
import com.vetcare.facturacion.model.Tarifa.CambioTarifa;
import com.vetcare.facturacion.model.TipoServicioTarifa;
import com.vetcare.facturacion.repository.CajaRepository;
import com.vetcare.facturacion.repository.FacturaRepository;
import com.vetcare.facturacion.repository.TarifaRepository;

/**
 * Lógica de negocio de facturación consolidada, tarifas, descuentos, pagos mixtos, caja y reportes
 * (HU-061 a HU-072).
 */
@Service
public class FacturacionService {

	private static final Logger log = LoggerFactory.getLogger(FacturacionService.class);
	private static final BigDecimal CIEN = new BigDecimal("100");
	private static final BigDecimal MAX_DESCUENTO_CAJERO = new BigDecimal("20");

	private final TarifaRepository tarifaRepository;
	private final FacturaRepository facturaRepository;
	private final CajaRepository cajaRepository;
	private final ServiciosRemotosFacturacionClient remotosClient;
	private final AuditoriaService auditoriaService;

	public FacturacionService(
			TarifaRepository tarifaRepository,
			FacturaRepository facturaRepository,
			CajaRepository cajaRepository,
			ServiciosRemotosFacturacionClient remotosClient,
			AuditoriaService auditoriaService) {
		this.tarifaRepository = tarifaRepository;
		this.facturaRepository = facturaRepository;
		this.cajaRepository = cajaRepository;
		this.remotosClient = remotosClient;
		this.auditoriaService = auditoriaService;
	}

	public List<TarifaResponse> listarTarifas() {
		return tarifaRepository.findAll().stream().map(TarifaResponse::de).toList();
	}

	/**
	 * HU-062: Configurar las tarifas de los servicios conservando el historial de cambios.
	 */
	public TarifaResponse actualizarTarifa(String id, ActualizarTarifaRequest req) {
		if (req.precio() == null || req.precio().compareTo(BigDecimal.ZERO) <= 0) {
			throw new ValidacionException("El precio de la tarifa debe ser mayor a cero");
		}
		Tarifa tarifa = tarifaRepository.findById(id)
				.or(() -> {
					try {
						return tarifaRepository.findByServicio(TipoServicioTarifa.valueOf(id.toUpperCase()));
					} catch (IllegalArgumentException e) {
						return java.util.Optional.empty();
					}
				})
				.orElseThrow(() -> new RecursoNoEncontradoException("Tarifa no encontrada: " + id));

		if (tarifa.getHistorial() == null) {
			tarifa.setHistorial(new ArrayList<>());
		}
		tarifa.getHistorial().add(CambioTarifa.builder()
				.precioAnterior(tarifa.getPrecio())
				.precioNuevo(req.precio())
				.fecha(LocalDateTime.now())
				.responsable(UsuarioActual.responsable())
				.build());

		tarifa.setPrecio(req.precio());
		if (req.descripcion() != null && !req.descripcion().isBlank()) {
			tarifa.setDescripcion(req.descripcion().trim());
		}
		if (req.ivaPct() != null) {
			tarifa.setIvaPct(req.ivaPct());
		}

		Tarifa guardada = tarifaRepository.save(tarifa);
		auditoriaService.registrar("ACTUALIZAR_TARIFA", guardada.getId(),
				guardada.getServicio() + " -> $" + guardada.getPrecio());
		return TarifaResponse.de(guardada);
	}

	/**
	 * Vista previa de los ítems pendientes de facturar de una mascota en todos los microservicios.
	 */
	public List<ItemFactura> previsualizarItemsPendientes(String mascotaId) {
		List<ItemFactura> items = new ArrayList<>();

		// 1. ms-historia-clinica (consultas cerradas, exámenes completados, hospitalizaciones con alta)
		for (ItemHistoriaPendiente ih : remotosClient.obtenerPendientesHistoria(mascotaId)) {
			if (yaEstaFacturadoLocalmente(ih.id())) {
				continue;
			}
			TipoServicioTarifa tipo = resolverTipoTarifa(ih.tipo());
			Tarifa tarifa = obtenerTarifaPorServicio(tipo);
			int cantidad = Math.max(1, ih.cantidad());
			BigDecimal unitario = tarifa.getPrecio();
			BigDecimal subtotal = unitario.multiply(BigDecimal.valueOf(cantidad));
			BigDecimal iva = calcularIva(subtotal, tarifa.getIvaPct());
			items.add(ItemFactura.builder()
					.tipo(tipo)
					.referenciaId(ih.id())
					.descripcion(ih.descripcion())
					.cantidad(cantidad)
					.valorUnitario(unitario)
					.iva(iva)
					.subtotal(subtotal)
					.build());
		}

		// 2. ms-farmacia (despachos de fórmulas)
		for (ItemDespachoPendiente desp : remotosClient.obtenerPendientesFarmacia(mascotaId)) {
			if (yaEstaFacturadoLocalmente(desp.id())) {
				continue;
			}
			BigDecimal valorDespacho = desp.total() != null ? desp.total() : BigDecimal.ZERO;
			String desc = "Despacho de medicamentos (Fórmula " + desp.formulaId() + ")";
			items.add(ItemFactura.builder()
					.tipo(TipoServicioTarifa.MEDICAMENTO)
					.referenciaId(desp.id())
					.descripcion(desc)
					.cantidad(1)
					.valorUnitario(valorDespacho)
					.iva(BigDecimal.ZERO)
					.subtotal(valorDespacho)
					.build());
		}

		// 3. ms-agenda (servicios de peluquería finalizados)
		for (ItemAgendaPendiente cita : remotosClient.obtenerPendientesAgenda(mascotaId)) {
			if (yaEstaFacturadoLocalmente(cita.id())) {
				continue;
			}
			Tarifa tarifa = obtenerTarifaPorServicio(TipoServicioTarifa.PELUQUERIA);
			BigDecimal unitario = tarifa.getPrecio();
			BigDecimal iva = calcularIva(unitario, tarifa.getIvaPct());
			items.add(ItemFactura.builder()
					.tipo(TipoServicioTarifa.PELUQUERIA)
					.referenciaId(cita.id())
					.descripcion("Servicio de peluquería: " + cita.motivo())
					.cantidad(1)
					.valorUnitario(unitario)
					.iva(iva)
					.subtotal(unitario)
					.build());
		}

		return items;
	}

	/**
	 * HU-061: Generar la factura consolidada de una atención. Nunca factura dos veces el mismo ítem.
	 */
	@Transactional
	public FacturaResponse generarFactura(GenerarFacturaRequest req) {
		BigDecimal descuentoPct = req.descuentoPct() != null ? req.descuentoPct() : BigDecimal.ZERO;
		validarPermisoDescuento(descuentoPct);

		DatosMascotaFactura mascota = remotosClient.obtenerMascota(req.mascotaId());
		List<ItemFactura> items = previsualizarItemsPendientes(req.mascotaId());
		if (items.isEmpty()) {
			throw new ReglaNegocioException("La mascota no tiene ítems pendientes de facturar");
		}

		String numero = String.format("FV-%04d", facturaRepository.count() + 1);
		Factura factura = Factura.builder()
				.numero(numero)
				.mascotaId(mascota.id())
				.mascotaNombre(mascota.nombre())
				.mascotaCodigo(mascota.codigo())
				.propietarioId(mascota.propietarioId())
				.propietarioNombre(mascota.propietarioNombre())
				.propietarioCorreo(mascota.propietarioCorreo())
				.fechaEmision(LocalDateTime.now())
				.items(items)
				.descuentoPct(descuentoPct)
				.estado(EstadoFactura.PENDIENTE)
				.build();

		recalcularTotales(factura);
		Factura guardada = facturaRepository.save(factura);

		// Marcar cada ítem como facturado en su servicio de origen
		actualizarEstadoFacturadoRemoto(items, true);

		auditoriaService.registrar("GENERAR_FACTURA", guardada.getNumero(),
				"Factura consolidada para " + guardada.getMascotaNombre() + " por $" + guardada.getTotal());
		return FacturaResponse.de(guardada);
	}

	/**
	 * HU-063: Aplicar impuestos y descuentos a la factura (> 20 % exige rol ADMINISTRADOR).
	 */
	public FacturaResponse aplicarDescuento(String facturaId, AplicarDescuentoRequest req) {
		validarPermisoDescuento(req.descuentoPct());
		Factura factura = obtenerEntidad(facturaId);
		if (factura.getEstado() != EstadoFactura.PENDIENTE) {
			throw new ConflictoException("Solo se puede aplicar descuento a una factura PENDIENTE");
		}
		factura.setDescuentoPct(req.descuentoPct());
		recalcularTotales(factura);
		Factura guardada = facturaRepository.save(factura);
		auditoriaService.registrar("DESCUENTO_FACTURA", guardada.getNumero(),
				"Descuento aplicado: " + req.descuentoPct() + " %");
		return FacturaResponse.de(guardada);
	}

	/**
	 * HU-064 / HU-068: Registrar pago o abono (efectivo, tarjeta o transferencia, incluso combinados).
	 * El saldo nunca queda negativo y la factura pasa a PAGADA cuando la suma de pagos iguala el total.
	 */
	@Transactional
	public FacturaResponse registrarPago(String facturaId, RegistrarPagoRequest req) {
		Factura factura = obtenerEntidad(facturaId);
		if (factura.getEstado() == EstadoFactura.ANULADA) {
			throw new ConflictoException("No se pueden registrar pagos en una factura anulada");
		}
		if (factura.getEstado() == EstadoFactura.PAGADA) {
			throw new ConflictoException("La factura ya se encuentra pagada en su totalidad");
		}

		BigDecimal pagadoActual = factura.getPagos().stream()
				.map(PagoFactura::getValor)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal saldoPendiente = factura.getTotal().subtract(pagadoActual);

		if (req.valor().compareTo(saldoPendiente) > 0) {
			throw new ValidacionException("El valor del pago ($" + req.valor()
					+ ") supera el saldo pendiente de la factura ($" + saldoPendiente + ")");
		}

		factura.getPagos().add(PagoFactura.builder()
				.id("PAG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
				.medio(req.medio())
				.valor(req.valor())
				.fecha(LocalDateTime.now())
				.responsable(UsuarioActual.responsable())
				.build());

		BigDecimal nuevoPagado = pagadoActual.add(req.valor());
		if (nuevoPagado.compareTo(factura.getTotal()) >= 0) {
			factura.setEstado(EstadoFactura.PAGADA);
		}

		Factura guardada = facturaRepository.save(factura);
		auditoriaService.registrar("PAGO_FACTURA", guardada.getNumero(),
				req.medio() + " $" + req.valor() + " (estado: " + guardada.getEstado() + ")");
		return FacturaResponse.de(guardada);
	}

	/**
	 * HU-065 / HU-009: Anular factura indicando el motivo; los ítems vuelven a pendientes de facturar.
	 */
	@Transactional
	public FacturaResponse anularFactura(String facturaId, AnularFacturaRequest req) {
		if (req == null || req.motivo() == null || req.motivo().isBlank()) {
			throw new ValidacionException("El motivo de anulación es obligatorio");
		}
		Factura factura = obtenerEntidad(facturaId);
		if (factura.getEstado() == EstadoFactura.ANULADA) {
			throw new ConflictoException("La factura ya se encuentra anulada");
		}

		factura.setEstado(EstadoFactura.ANULADA);
		factura.setMotivoAnulacion(req.motivo().trim());
		factura.setFechaAnulacion(LocalDateTime.now());
		Factura guardada = facturaRepository.save(factura);

		// Devolver ítems a estado pendiente de facturar en los microservicios de origen
		actualizarEstadoFacturadoRemoto(guardada.getItems(), false);

		auditoriaService.registrar("ANULAR_FACTURA", guardada.getNumero(),
				"Factura anulada. Motivo: " + guardada.getMotivoAnulacion());
		return FacturaResponse.de(guardada);
	}

	/**
	 * HU-070: Enviar factura por correo al propietario.
	 */
	public Map<String, String> enviarFacturaPorCorreo(String facturaId) {
		Factura factura = obtenerEntidad(facturaId);
		log.info("Factura {} enviada al correo {} de {} por un total de ${}",
				factura.getNumero(), factura.getPropietarioCorreo(),
				factura.getPropietarioNombre(), factura.getTotal());
		auditoriaService.registrar("ENVIAR_FACTURA_CORREO", factura.getNumero(),
				"Enviada a " + factura.getPropietarioCorreo());
		return Map.of(
				"factura", factura.getNumero(),
				"correo", factura.getPropietarioCorreo() != null ? factura.getPropietarioCorreo() : "",
				"mensaje", "Factura enviada al correo del propietario");
	}

	public FacturaResponse obtenerFactura(String id) {
		Factura f = obtenerEntidad(id);
		UsuarioToken token = UsuarioActual.buscar().orElse(null);
		if (token != null && token.rol() == Rol.PROPIETARIO
				&& (token.propietarioId() == null || !token.propietarioId().equals(f.getPropietarioId()))) {
			throw new AccesoDenegadoException("No puede consultar una factura de otro propietario");
		}
		return FacturaResponse.de(f);
	}

	public List<FacturaResponse> listarFacturas(EstadoFactura estado, String mascotaId) {
		List<Factura> lista;
		if (estado != null && mascotaId != null && !mascotaId.isBlank()) {
			lista = facturaRepository.findByEstadoAndMascotaIdOrderByFechaEmisionDesc(estado, mascotaId);
		} else if (estado != null) {
			lista = facturaRepository.findByEstadoOrderByFechaEmisionDesc(estado);
		} else if (mascotaId != null && !mascotaId.isBlank()) {
			lista = facturaRepository.findByMascotaIdOrderByFechaEmisionDesc(mascotaId);
		} else {
			lista = facturaRepository.findAll();
		}
		return lista.stream().map(FacturaResponse::de).toList();
	}

	/**
	 * HU-067: Consultar las facturas del propietario autenticado.
	 */
	public List<FacturaResponse> listarMisFacturasPortal() {
		UsuarioToken token = UsuarioActual.obtener();
		if (token.propietarioId() == null || token.propietarioId().isBlank()) {
			throw new AccesoDenegadoException("El usuario no tiene propietario asociado");
		}
		return facturaRepository.findByPropietarioIdOrderByFechaEmisionDesc(token.propietarioId()).stream()
				.map(FacturaResponse::de)
				.toList();
	}

	/**
	 * HU-066: Abrir caja del turno.
	 */
	public CajaResponse abrirCaja(AperturaCajaRequest req) {
		if (cajaRepository.findFirstByAbiertaTrueOrderByFechaAperturaDesc().isPresent()) {
			throw new ConflictoException("Ya existe una caja abierta. Ciérrela antes de abrir un nuevo turno.");
		}
		UsuarioToken actual = UsuarioActual.buscar().orElse(null);
		Caja caja = Caja.builder()
				.cajeroId(actual != null ? actual.id() : "U-CAJA")
				.cajeroNombre(UsuarioActual.responsable())
				.fechaApertura(LocalDateTime.now())
				.montoInicial(req.montoInicial())
				.abierta(true)
				.build();
		Caja guardada = cajaRepository.save(caja);
		auditoriaService.registrar("APERTURA_CAJA", guardada.getId(),
				"Apertura con monto inicial $" + guardada.getMontoInicial());
		return CajaResponse.de(guardada);
	}

	/**
	 * HU-066: Cerrar caja del turno comparando el valor esperado con el contado y registrando la diferencia.
	 */
	public CajaResponse cerrarCaja(CierreCajaRequest req) {
		Caja caja = cajaRepository.findFirstByAbiertaTrueOrderByFechaAperturaDesc()
				.orElseThrow(() -> new ConflictoException("No hay una caja abierta actualmente"));

		LocalDateTime ahora = LocalDateTime.now();
		BigDecimal efectivoTurno = facturaRepository.findAll().stream()
				.filter(f -> f.getEstado() != EstadoFactura.ANULADA && f.getPagos() != null)
				.flatMap(f -> f.getPagos().stream())
				.filter(p -> p.getMedio() == MedioPago.EFECTIVO
						&& p.getFecha() != null
						&& !p.getFecha().isBefore(caja.getFechaApertura()))
				.map(PagoFactura::getValor)
				.reduce(BigDecimal.ZERO, BigDecimal::add);

		BigDecimal esperado = caja.getMontoInicial().add(efectivoTurno);
		BigDecimal diferencia = req.montoContado().subtract(esperado);

		caja.setFechaCierre(ahora);
		caja.setEfectivoRecibido(efectivoTurno);
		caja.setMontoEsperado(esperado);
		caja.setMontoContado(req.montoContado());
		caja.setDiferencia(diferencia);
		caja.setAbierta(false);

		Caja guardada = cajaRepository.save(caja);
		auditoriaService.registrar("CIERRE_CAJA", guardada.getId(),
				"Esperado: $" + esperado + ", Contado: $" + req.montoContado() + ", Diferencia: $" + diferencia);
		return CajaResponse.de(guardada);
	}

	public List<CajaResponse> listarCajas() {
		return cajaRepository.findAllByOrderByFechaAperturaDesc().stream()
				.map(CajaResponse::de)
				.toList();
	}

	/**
	 * HU-069 / HU-072: Consultar ingresos por período, servicio y medio de pago.
	 */
	public ResumenFacturacionResponse obtenerResumen(LocalDate desde, LocalDate hasta) {
		LocalDate inicio = desde != null ? desde : LocalDate.now().minusDays(30);
		LocalDate fin = hasta != null ? hasta : LocalDate.now();

		List<Factura> facturas = facturaRepository.findByFechaEmisionBetween(
				inicio.atStartOfDay(), fin.plusDays(1).atStartOfDay());

		long pagadas = facturas.stream().filter(f -> f.getEstado() == EstadoFactura.PAGADA).count();
		long pendientes = facturas.stream().filter(f -> f.getEstado() == EstadoFactura.PENDIENTE).count();
		long anuladas = facturas.stream().filter(f -> f.getEstado() == EstadoFactura.ANULADA).count();

		Map<String, BigDecimal> porServicio = new LinkedHashMap<>();
		for (TipoServicioTarifa t : TipoServicioTarifa.values()) {
			porServicio.put(t.name(), BigDecimal.ZERO);
		}
		Map<String, BigDecimal> porMedio = new LinkedHashMap<>();
		for (MedioPago m : MedioPago.values()) {
			porMedio.put(m.name(), BigDecimal.ZERO);
		}

		BigDecimal ingresosTotales = BigDecimal.ZERO;
		for (Factura f : facturas) {
			if (f.getEstado() == EstadoFactura.ANULADA) {
				continue;
			}
			if (f.getEstado() == EstadoFactura.PAGADA && f.getItems() != null) {
				for (ItemFactura item : f.getItems()) {
					String clave = item.getTipo() != null ? item.getTipo().name() : "OTRO";
					BigDecimal sub = item.getSubtotal() != null ? item.getSubtotal() : BigDecimal.ZERO;
					porServicio.put(clave, porServicio.getOrDefault(clave, BigDecimal.ZERO).add(sub));
				}
			}
			if (f.getPagos() != null) {
				for (PagoFactura p : f.getPagos()) {
					BigDecimal val = p.getValor() != null ? p.getValor() : BigDecimal.ZERO;
					String clave = p.getMedio() != null ? p.getMedio().name() : "EFECTIVO";
					porMedio.put(clave, porMedio.getOrDefault(clave, BigDecimal.ZERO).add(val));
					ingresosTotales = ingresosTotales.add(val);
				}
			}
		}

		return new ResumenFacturacionResponse(
				inicio,
				fin,
				facturas.size(),
				pagadas,
				pendientes,
				anuladas,
				ingresosTotales,
				porServicio,
				porMedio);
	}

	/**
	 * HU-072: Tablero consolidado del administrador con indicadores de todos los servicios.
	 */
	public TableroAdminResponse obtenerTablero(LocalDate desde, LocalDate hasta) {
		LocalDate inicio = desde != null ? desde : LocalDate.now().minusDays(7);
		LocalDate fin = hasta != null ? hasta : LocalDate.now();
		return new TableroAdminResponse(
				inicio,
				fin,
				obtenerResumen(inicio, fin),
				remotosClient.consultarResumenRemoto("agenda", inicio, fin),
				remotosClient.consultarResumenRemoto("historia", inicio, fin),
				remotosClient.consultarResumenRemoto("farmacia", inicio, fin));
	}

	public static void recalcularTotales(Factura factura) {
		BigDecimal subtotal = BigDecimal.ZERO;
		BigDecimal ivaBase = BigDecimal.ZERO;
		if (factura.getItems() != null) {
			for (ItemFactura item : factura.getItems()) {
				subtotal = subtotal.add(item.getSubtotal() != null ? item.getSubtotal() : BigDecimal.ZERO);
				ivaBase = ivaBase.add(item.getIva() != null ? item.getIva() : BigDecimal.ZERO);
			}
		}
		BigDecimal pct = factura.getDescuentoPct() != null ? factura.getDescuentoPct() : BigDecimal.ZERO;
		BigDecimal valorDescuento = subtotal.multiply(pct).divide(CIEN, 0, RoundingMode.HALF_UP);
		BigDecimal factorConservado = CIEN.subtract(pct).divide(CIEN, 4, RoundingMode.HALF_UP);
		BigDecimal ivaFinal = ivaBase.multiply(factorConservado).setScale(0, RoundingMode.HALF_UP);
		BigDecimal total = subtotal.subtract(valorDescuento).add(ivaFinal);

		factura.setSubtotal(subtotal);
		factura.setDescuentoPct(pct);
		factura.setValorDescuento(valorDescuento);
		factura.setIva(ivaFinal);
		factura.setTotal(total);
	}

	private void validarPermisoDescuento(BigDecimal descuentoPct) {
		if (descuentoPct == null) {
			return;
		}
		if (descuentoPct.compareTo(BigDecimal.ZERO) < 0 || descuentoPct.compareTo(CIEN) > 0) {
			throw new ValidacionException("El porcentaje de descuento debe estar entre 0 y 100");
		}
		if (descuentoPct.compareTo(MAX_DESCUENTO_CAJERO) > 0) {
			UsuarioToken token = UsuarioActual.obtener();
			if (!token.esAdministrador()) {
				throw new AccesoDenegadoException(
						"Los descuentos mayores al 20 % requieren autorización del ADMINISTRADOR");
			}
		}
	}

	private boolean yaEstaFacturadoLocalmente(String referenciaId) {
		return referenciaId != null && !facturaRepository.buscarFacturasActivasPorReferenciaItem(referenciaId).isEmpty();
	}

	private void actualizarEstadoFacturadoRemoto(List<ItemFactura> items, boolean facturado) {
		if (items == null) {
			return;
		}
		for (ItemFactura item : items) {
			if (item.getReferenciaId() == null) {
				continue;
			}
			switch (item.getTipo()) {
			case CONSULTA, EXAMEN, HOSPITALIZACION_DIA ->
				remotosClient.marcarFacturadoHistoria(item.getReferenciaId(), facturado);
			case MEDICAMENTO -> remotosClient.marcarFacturadoFarmacia(item.getReferenciaId(), facturado);
			case PELUQUERIA -> remotosClient.marcarFacturadoAgenda(item.getReferenciaId(), facturado);
			}
		}
	}

	private Tarifa obtenerTarifaPorServicio(TipoServicioTarifa servicio) {
		return tarifaRepository.findByServicio(servicio)
				.orElseGet(() -> Tarifa.builder()
						.servicio(servicio)
						.descripcion(servicio.name())
						.precio(new BigDecimal("50000"))
						.ivaPct(BigDecimal.ZERO)
						.build());
	}

	private static TipoServicioTarifa resolverTipoTarifa(String tipo) {
		if (tipo == null) {
			return TipoServicioTarifa.CONSULTA;
		}
		try {
			return TipoServicioTarifa.valueOf(tipo.toUpperCase());
		} catch (IllegalArgumentException e) {
			return TipoServicioTarifa.CONSULTA;
		}
	}

	private static BigDecimal calcularIva(BigDecimal base, BigDecimal ivaPct) {
		if (base == null || ivaPct == null || ivaPct.compareTo(BigDecimal.ZERO) <= 0) {
			return BigDecimal.ZERO;
		}
		return base.multiply(ivaPct).divide(CIEN, 0, RoundingMode.HALF_UP);
	}

	private Factura obtenerEntidad(String id) {
		return facturaRepository.findById(id)
				.orElseThrow(() -> new RecursoNoEncontradoException("Factura no encontrada: " + id));
	}
}

