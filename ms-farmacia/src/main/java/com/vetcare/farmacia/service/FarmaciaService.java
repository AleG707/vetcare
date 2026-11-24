package com.vetcare.farmacia.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
import com.vetcare.farmacia.client.HistoriaClinicaClient;
import com.vetcare.farmacia.client.HistoriaClinicaClient.ItemFormulaRemota;
import com.vetcare.farmacia.client.HistoriaClinicaClient.VigenciaFormulaRemota;
import com.vetcare.farmacia.dto.DespacharFormulaRequest;
import com.vetcare.farmacia.dto.DespacharFormulaRequest.ItemDespachoRequest;
import com.vetcare.farmacia.dto.DespachoResponse;
import com.vetcare.farmacia.dto.LoteRequest;
import com.vetcare.farmacia.dto.LoteResponse;
import com.vetcare.farmacia.dto.MedicamentoRequest;
import com.vetcare.farmacia.dto.MedicamentoResponse;
import com.vetcare.farmacia.dto.MovimientoKardexResponse;
import com.vetcare.farmacia.dto.OrdenCompraDtos.ConfirmarOrdenCompraRequest;
import com.vetcare.farmacia.dto.OrdenCompraDtos.CrearOrdenCompraRequest;
import com.vetcare.farmacia.dto.OrdenCompraDtos.ItemOrdenRequest;
import com.vetcare.farmacia.dto.OrdenCompraDtos.OrdenCompraResponse;
import com.vetcare.farmacia.dto.OrdenCompraDtos.RecepcionOrdenCompraRequest;
import com.vetcare.farmacia.dto.OrdenCompraDtos.RecepcionOrdenCompraRequest.ItemRecepcion;
import com.vetcare.farmacia.dto.ProveedorRequest;
import com.vetcare.farmacia.dto.ProveedorResponse;
import com.vetcare.farmacia.dto.ResumenFarmaciaResponse;
import com.vetcare.farmacia.model.Despacho;
import com.vetcare.farmacia.model.Despacho.ItemDespacho;
import com.vetcare.farmacia.model.EstadoOrdenCompra;
import com.vetcare.farmacia.model.Lote;
import com.vetcare.farmacia.model.Medicamento;
import com.vetcare.farmacia.model.MovimientoInventario;
import com.vetcare.farmacia.model.OrdenCompra;
import com.vetcare.farmacia.model.OrdenCompra.ItemOrdenCompra;
import com.vetcare.farmacia.model.Proveedor;
import com.vetcare.farmacia.model.TipoMovimiento;
import com.vetcare.farmacia.repository.DespachoRepository;
import com.vetcare.farmacia.repository.LoteRepository;
import com.vetcare.farmacia.repository.MedicamentoRepository;
import com.vetcare.farmacia.repository.MovimientoInventarioRepository;
import com.vetcare.farmacia.repository.OrdenCompraRepository;
import com.vetcare.farmacia.repository.ProveedorRepository;

/**
 * Lógica de negocio de farmacia, inventario FEFO (RN-04), despachos con fórmula vigente (RN-02) y compras
 * (HU-051 a HU-060).
 */
@Service
public class FarmaciaService {

	private final MedicamentoRepository medicamentoRepository;
	private final LoteRepository loteRepository;
	private final MovimientoInventarioRepository movimientoRepository;
	private final DespachoRepository despachoRepository;
	private final ProveedorRepository proveedorRepository;
	private final OrdenCompraRepository ordenCompraRepository;
	private final HistoriaClinicaClient historiaClient;
	private final AuditoriaService auditoriaService;

	public FarmaciaService(
			MedicamentoRepository medicamentoRepository,
			LoteRepository loteRepository,
			MovimientoInventarioRepository movimientoRepository,
			DespachoRepository despachoRepository,
			ProveedorRepository proveedorRepository,
			OrdenCompraRepository ordenCompraRepository,
			HistoriaClinicaClient historiaClient,
			AuditoriaService auditoriaService) {
		this.medicamentoRepository = medicamentoRepository;
		this.loteRepository = loteRepository;
		this.movimientoRepository = movimientoRepository;
		this.despachoRepository = despachoRepository;
		this.proveedorRepository = proveedorRepository;
		this.ordenCompraRepository = ordenCompraRepository;
		this.historiaClient = historiaClient;
		this.auditoriaService = auditoriaService;
	}

	/**
	 * HU-051 / RN-04: Registrar medicamentos e insumos con código único, presentación, precio y stock mínimo.
	 */
	public MedicamentoResponse registrarMedicamento(MedicamentoRequest req) {
		if (req.precio() == null || req.precio().compareTo(BigDecimal.ZERO) < 0 || req.stockMinimo() < 0) {
			throw new ValidacionException("El precio y el stock mínimo no pueden ser negativos");
		}
		String codigo = req.codigo().trim().toUpperCase();
		if (medicamentoRepository.existsByCodigoIgnoreCase(codigo)) {
			throw new ConflictoException("El código del medicamento ya existe: " + codigo);
		}
		Medicamento med = Medicamento.builder()
				.id(codigo)
				.codigo(codigo)
				.nombre(req.nombre().trim())
				.presentacion(req.presentacion().trim())
				.precio(req.precio())
				.stockMinimo(req.stockMinimo())
				.stockTotal(0)
				.build();
		Medicamento guardado = medicamentoRepository.save(med);
		auditoriaService.registrar("CREAR_MEDICAMENTO", guardado.getId(),
				guardado.getCodigo() + " - " + guardado.getNombre());
		return MedicamentoResponse.de(guardado, List.of());
	}

	public List<MedicamentoResponse> listarMedicamentos() {
		return medicamentoRepository.findAll().stream()
				.map(m -> MedicamentoResponse.de(m, loteRepository.findByMedicamentoIdOrderByFechaVencimientoAsc(m.getId())))
				.toList();
	}

	public MedicamentoResponse obtenerMedicamento(String id) {
		Medicamento m = buscarMedicamento(id);
		return MedicamentoResponse.de(m, loteRepository.findByMedicamentoIdOrderByFechaVencimientoAsc(m.getId()));
	}

	/**
	 * HU-052 / RN-04: Registrar lote con fecha de vencimiento (rechaza lotes ya vencidos con 400).
	 */
	@Transactional
	public LoteResponse registrarLote(String medicamentoId, LoteRequest req) {
		if (req.cantidad() <= 0) {
			throw new ValidacionException("La cantidad del lote debe ser mayor a cero");
		}
		if (req.fechaVencimiento() == null || req.fechaVencimiento().isBefore(LocalDate.now())) {
			throw new ValidacionException("Lote vencido");
		}
		Medicamento med = buscarMedicamento(medicamentoId);
		Lote lote = Lote.builder()
				.medicamentoId(med.getId())
				.medicamentoNombre(med.getNombre())
				.numeroLote(req.numeroLote().trim().toUpperCase())
				.cantidad(req.cantidad())
				.fechaVencimiento(req.fechaVencimiento())
				.build();
		Lote loteGuardado = loteRepository.save(lote);

		int nuevoSaldo = med.getStockTotal() + req.cantidad();
		med.setStockTotal(nuevoSaldo);
		medicamentoRepository.save(med);

		movimientoRepository.save(MovimientoInventario.builder()
				.medicamentoId(med.getId())
				.loteId(loteGuardado.getId())
				.numeroLote(loteGuardado.getNumeroLote())
				.tipo(TipoMovimiento.ENTRADA)
				.cantidad(req.cantidad())
				.saldo(nuevoSaldo)
				.responsable(UsuarioActual.responsable())
				.fecha(LocalDateTime.now())
				.referencia("Ingreso de lote " + loteGuardado.getNumeroLote())
				.build());

		auditoriaService.registrar("INGRESAR_LOTE", loteGuardado.getId(),
				med.getNombre() + " lote " + loteGuardado.getNumeroLote() + " (+" + req.cantidad() + ")");
		return LoteResponse.de(loteGuardado);
	}

	/**
	 * HU-053 / RN-02 / RN-04: Despachar los medicamentos de una fórmula médica vigente aplicando FEFO de forma atómica.
	 */
	@Transactional
	public DespachoResponse despachar(DespacharFormulaRequest req) {
		VigenciaFormulaRemota vigencia = historiaClient.consultarVigenciaFormula(req.formulaId());
		if (vigencia == null || !vigencia.vigente()) {
			throw new ReglaNegocioException("No se puede despachar sin fórmula vigente");
		}

		List<ItemDespachoRequest> solicitados = construirItemsSolicitados(req, vigencia);
		if (solicitados.isEmpty()) {
			throw new ReglaNegocioException("No hay cantidades pendientes por despachar en la fórmula");
		}

		// Fase 1 (atómica): validar cantidades pendientes en la fórmula (RN-02) y stock disponible en lotes vigentes (RN-04)
		// antes de realizar cualquier escritura en base de datos.
		LocalDate hoy = LocalDate.now();
		Map<String, Medicamento> medicamentosMap = new LinkedHashMap<>();
		Map<String, List<Lote>> lotesVigentesMap = new LinkedHashMap<>();

		for (ItemDespachoRequest itemReq : solicitados) {
			ItemFormulaRemota itemFormula = vigencia.items().stream()
					.filter(i -> coincideMedicamento(i.medicamentoId(), itemReq.medicamentoId()))
					.findFirst()
					.orElseThrow(() -> new ReglaNegocioException(
							"El medicamento " + itemReq.medicamentoId() + " no pertenece a la fórmula"));

			if (itemReq.cantidad() <= 0 || itemReq.cantidad() > itemFormula.cantidadPendiente()) {
				throw new ReglaNegocioException("La cantidad solicitada (" + itemReq.cantidad()
						+ ") supera la cantidad pendiente de la fórmula (" + itemFormula.cantidadPendiente() + ")");
			}

			Medicamento med = buscarMedicamento(itemFormula.medicamentoId());
			List<Lote> lotesVigentes = loteRepository.findByMedicamentoIdOrderByFechaVencimientoAsc(med.getId())
					.stream()
					.filter(l -> l.getCantidad() > 0
							&& l.getFechaVencimiento() != null
							&& !l.getFechaVencimiento().isBefore(hoy))
					.toList();

			int stockDisponibleEnLotes = lotesVigentes.stream().mapToInt(Lote::getCantidad).sum();
			if (med.getStockTotal() < itemReq.cantidad() || stockDisponibleEnLotes < itemReq.cantidad()) {
				throw new ConflictoException("Stock insuficiente");
			}

			medicamentosMap.put(itemFormula.medicamentoId(), med);
			lotesVigentesMap.put(itemFormula.medicamentoId(), lotesVigentes);
		}

		// Fase 2: descontar stock por FEFO (primero el lote que vence antes) y registrar movimientos en el kardex.
		List<ItemDespacho> itemsDespachados = new ArrayList<>();
		List<Map<String, Object>> notificacionFormula = new ArrayList<>();
		String responsable = UsuarioActual.responsable();
		LocalDateTime ahora = LocalDateTime.now();

		for (ItemDespachoRequest itemReq : solicitados) {
			ItemFormulaRemota itemFormula = vigencia.items().stream()
					.filter(i -> coincideMedicamento(i.medicamentoId(), itemReq.medicamentoId()))
					.findFirst()
					.orElseThrow();
			Medicamento med = medicamentosMap.get(itemFormula.medicamentoId());
			List<Lote> lotes = lotesVigentesMap.get(itemFormula.medicamentoId());

			int porDespachar = itemReq.cantidad();
			int saldoActual = med.getStockTotal();

			for (Lote lote : lotes) {
				if (porDespachar <= 0) {
					break;
				}
				int tomar = Math.min(porDespachar, lote.getCantidad());
				lote.setCantidad(lote.getCantidad() - tomar);
				loteRepository.save(lote);

				saldoActual -= tomar;
				porDespachar -= tomar;

				movimientoRepository.save(MovimientoInventario.builder()
						.medicamentoId(med.getId())
						.loteId(lote.getId())
						.numeroLote(lote.getNumeroLote())
						.tipo(TipoMovimiento.DESPACHO)
						.cantidad(tomar)
						.saldo(saldoActual)
						.responsable(responsable)
						.fecha(ahora)
						.referencia("Despacho fórmula " + vigencia.formulaId())
						.build());

				BigDecimal precio = med.getPrecio() != null ? med.getPrecio() : BigDecimal.ZERO;
				itemsDespachados.add(ItemDespacho.builder()
						.medicamentoId(med.getId())
						.medicamentoNombre(med.getNombre())
						.loteId(lote.getId())
						.numeroLote(lote.getNumeroLote())
						.cantidad(tomar)
						.precioUnitario(precio)
						.subtotal(precio.multiply(BigDecimal.valueOf(tomar)))
						.build());
			}

			med.setStockTotal(saldoActual);
			medicamentoRepository.save(med);

			notificacionFormula.add(Map.of(
					"medicamentoId", itemFormula.medicamentoId(),
					"cantidad", itemReq.cantidad()));
		}

		Despacho despacho = Despacho.builder()
				.formulaId(vigencia.formulaId())
				.mascotaId(vigencia.mascotaId())
				.mascotaNombre(vigencia.mascotaNombre())
				.items(itemsDespachados)
				.fecha(ahora)
				.responsable(responsable)
				.facturado(false)
				.build();

		Despacho guardado = despachoRepository.save(despacho);
		historiaClient.registrarDespachoEnFormula(vigencia.formulaId(), notificacionFormula);

		auditoriaService.registrar("DESPACHAR_FORMULA", guardado.getId(),
				"Despacho de fórmula " + vigencia.formulaId() + " para " + vigencia.mascotaNombre());
		return DespachoResponse.de(guardado);
	}

	/**
	 * HU-054 / RN-04: Recibir alertas de stock mínimo (stock <= stockMinimo).
	 */
	public List<MedicamentoResponse> listarAlertasStock() {
		return medicamentoRepository.findAll().stream()
				.filter(Medicamento::enAlertaStock)
				.map(m -> MedicamentoResponse.de(m, loteRepository.findByMedicamentoIdOrderByFechaVencimientoAsc(m.getId())))
				.toList();
	}

	/**
	 * HU-055 / RN-04: Consultar el kardex de un medicamento.
	 */
	public List<MovimientoKardexResponse> consultarKardex(String medicamentoId) {
		Medicamento med = buscarMedicamento(medicamentoId);
		return movimientoRepository.findByMedicamentoIdOrderByFechaDesc(med.getId()).stream()
				.map(MovimientoKardexResponse::de)
				.toList();
	}

	/**
	 * HU-056 / RN-04: Consultar lotes próximos a vencer en los próximos N días.
	 */
	public List<LoteResponse> listarLotesPorVencer(int dias) {
		LocalDate hoy = LocalDate.now();
		LocalDate limite = hoy.plusDays(Math.max(1, dias));
		return loteRepository
				.findByFechaVencimientoBetweenAndCantidadGreaterThanOrderByFechaVencimientoAsc(hoy, limite, 0)
				.stream()
				.map(LoteResponse::de)
				.toList();
	}

	public List<DespachoResponse> listarDespachos() {
		return despachoRepository.findAll().stream()
				.map(DespachoResponse::de)
				.toList();
	}

	public List<DespachoResponse> listarDespachosPendientesFacturar(String mascotaId) {
		return despachoRepository.findByMascotaIdAndFacturadoFalse(mascotaId).stream()
				.map(DespachoResponse::de)
				.toList();
	}

	public DespachoResponse marcarDespachoFacturado(String despachoId, Boolean facturado) {
		Despacho d = despachoRepository.findById(despachoId)
				.orElseThrow(() -> new RecursoNoEncontradoException("Despacho no encontrado"));
		d.setFacturado(facturado == null || facturado);
		return DespachoResponse.de(despachoRepository.save(d));
	}

	/**
	 * HU-057: Registrar proveedor de medicamentos e insumos.
	 */
	public ProveedorResponse registrarProveedor(ProveedorRequest req) {
		String nit = req.nit().trim();
		if (proveedorRepository.existsByNit(nit)) {
			throw new ConflictoException("Ya existe un proveedor con el NIT " + nit);
		}
		Proveedor p = Proveedor.builder()
				.nit(nit)
				.nombre(req.nombre().trim())
				.contacto(req.contacto().trim())
				.telefono(req.telefono())
				.correo(req.correo())
				.activo(true)
				.build();
		Proveedor guardado = proveedorRepository.save(p);
		auditoriaService.registrar("CREAR_PROVEEDOR", guardado.getId(),
				guardado.getNombre() + " (NIT " + guardado.getNit() + ")");
		return ProveedorResponse.de(guardado);
	}

	public List<ProveedorResponse> listarProveedores() {
		return proveedorRepository.findAll().stream().map(ProveedorResponse::de).toList();
	}

	/**
	 * HU-058 / RN-04: Generar orden de compra (si no se indican ítems, sugiere cantidades para los medicamentos bajo el mínimo).
	 */
	public OrdenCompraResponse crearOrdenCompra(CrearOrdenCompraRequest req) {
		Proveedor proveedor = proveedorRepository.findById(req.proveedorId())
				.orElseThrow(() -> new RecursoNoEncontradoException("Proveedor no encontrado"));

		List<ItemOrdenCompra> items = new ArrayList<>();
		if (req.items() != null && !req.items().isEmpty()) {
			for (ItemOrdenRequest ir : req.items()) {
				Medicamento m = buscarMedicamento(ir.medicamentoId());
				items.add(ItemOrdenCompra.builder()
						.medicamentoId(m.getId())
						.medicamentoNombre(m.getNombre())
						.cantidadSolicitada(ir.cantidadSolicitada())
						.cantidadRecibida(0)
						.build());
			}
		} else {
			for (Medicamento m : medicamentoRepository.findAll()) {
				if (m.enAlertaStock()) {
					int sugerida = Math.max(m.getStockMinimo(), (m.getStockMinimo() * 2) - m.getStockTotal());
					items.add(ItemOrdenCompra.builder()
							.medicamentoId(m.getId())
							.medicamentoNombre(m.getNombre())
							.cantidadSolicitada(sugerida)
							.cantidadRecibida(0)
							.build());
				}
			}
		}

		if (items.isEmpty()) {
			throw new ValidacionException("Debe indicar al menos un medicamento o tener medicamentos en alerta de stock");
		}

		String numero = String.format("OC-%04d", ordenCompraRepository.count() + 1);
		OrdenCompra orden = OrdenCompra.builder()
				.numero(numero)
				.proveedorId(proveedor.getId())
				.proveedorNombre(proveedor.getNombre())
				.items(items)
				.estado(EstadoOrdenCompra.ENVIADA)
				.fechaCreacion(LocalDateTime.now())
				.build();

		OrdenCompra guardada = ordenCompraRepository.save(orden);
		auditoriaService.registrar("CREAR_ORDEN_COMPRA", guardada.getId(),
				guardada.getNumero() + " a " + proveedor.getNombre());
		return OrdenCompraResponse.de(guardada);
	}

	public List<OrdenCompraResponse> listarOrdenesCompra() {
		return ordenCompraRepository.findAll().stream()
				.map(OrdenCompraResponse::de)
				.toList();
	}

	/**
	 * HU-059: Consultar las órdenes de compra asignadas al proveedor autenticado.
	 */
	public List<OrdenCompraResponse> listarMisOrdenesProveedor() {
		UsuarioToken token = UsuarioActual.obtener();
		if (token.rol() == Rol.ADMINISTRADOR && (token.proveedorId() == null || token.proveedorId().isBlank())) {
			return listarOrdenesCompra();
		}
		if (token.proveedorId() == null || token.proveedorId().isBlank()) {
			throw new AccesoDenegadoException("El usuario autenticado no tiene proveedor asociado");
		}
		return ordenCompraRepository.findByProveedorIdOrderByFechaCreacionDesc(token.proveedorId()).stream()
				.map(OrdenCompraResponse::de)
				.toList();
	}

	/**
	 * HU-059: Confirmar orden de compra con fecha estimada de entrega (403 si pertenece a otro proveedor).
	 */
	public OrdenCompraResponse confirmarOrdenProveedor(String ordenId, ConfirmarOrdenCompraRequest req) {
		OrdenCompra orden = ordenCompraRepository.findById(ordenId)
				.orElseThrow(() -> new RecursoNoEncontradoException("Orden de compra no encontrada"));

		UsuarioToken token = UsuarioActual.obtener();
		if (token.rol() == Rol.PROVEEDOR
				&& (token.proveedorId() == null || !token.proveedorId().equals(orden.getProveedorId()))) {
			throw new AccesoDenegadoException("No puede confirmar una orden de compra de otro proveedor");
		}

		if (orden.getEstado() == EstadoOrdenCompra.RECIBIDA) {
			throw new ConflictoException("La orden de compra ya fue recibida");
		}

		orden.setFechaEntregaEstimada(req.fechaEntregaEstimada());
		orden.setEstado(EstadoOrdenCompra.CONFIRMADA);
		OrdenCompra guardada = ordenCompraRepository.save(orden);
		auditoriaService.registrar("CONFIRMAR_ORDEN_COMPRA", guardada.getId(),
				"Confirmada con entrega estimada " + req.fechaEntregaEstimada());
		return OrdenCompraResponse.de(guardada);
	}

	/**
	 * HU-060 / RN-04: Registrar la recepción de mercancía de una orden de compra ingresando el stock por lote.
	 */
	@Transactional
	public OrdenCompraResponse registrarRecepcionOrden(String ordenId, RecepcionOrdenCompraRequest req) {
		OrdenCompra orden = ordenCompraRepository.findById(ordenId)
				.orElseThrow(() -> new RecursoNoEncontradoException("Orden de compra no encontrada"));
		if (orden.getEstado() == EstadoOrdenCompra.RECIBIDA) {
			throw new ConflictoException("La orden de compra ya fue recibida");
		}

		for (ItemRecepcion rec : req.items()) {
			registrarLote(rec.medicamentoId(),
					new LoteRequest(rec.numeroLote(), rec.cantidad(), rec.fechaVencimiento()));
			orden.getItems().stream()
					.filter(i -> coincideMedicamento(i.getMedicamentoId(), rec.medicamentoId()))
					.findFirst()
					.ifPresent(i -> i.setCantidadRecibida(i.getCantidadRecibida() + rec.cantidad()));
		}

		orden.setEstado(EstadoOrdenCompra.RECIBIDA);
		orden.setFechaRecepcion(LocalDateTime.now());
		OrdenCompra guardada = ordenCompraRepository.save(orden);
		auditoriaService.registrar("RECEPCION_ORDEN_COMPRA", guardada.getId(),
				"Mercancía recibida de orden " + guardada.getNumero());
		return OrdenCompraResponse.de(guardada);
	}

	/**
	 * HU-072: Resumen de farmacia para el tablero del administrador.
	 */
	public ResumenFarmaciaResponse obtenerResumen(LocalDate desde, LocalDate hasta) {
		LocalDate inicio = desde != null ? desde : LocalDate.now().minusDays(7);
		LocalDate fin = hasta != null ? hasta : LocalDate.now();

		List<Despacho> despachos = despachoRepository.findByFechaBetween(
				inicio.atStartOfDay(), fin.plusDays(1).atStartOfDay());
		BigDecimal valorTotal = despachos.stream()
				.map(d -> DespachoResponse.de(d).total())
				.reduce(BigDecimal.ZERO, BigDecimal::add);

		List<MedicamentoResponse> alertas = listarAlertasStock();
		long porVencer = listarLotesPorVencer(30).size();

		return new ResumenFarmaciaResponse(
				inicio,
				fin,
				despachos.size(),
				valorTotal,
				alertas.size(),
				porVencer,
				alertas);
	}

	private List<ItemDespachoRequest> construirItemsSolicitados(DespacharFormulaRequest req,
			VigenciaFormulaRemota vigencia) {
		if (req.items() != null && !req.items().isEmpty()) {
			return req.items();
		}
		if (vigencia.items() == null) {
			return List.of();
		}
		return vigencia.items().stream()
				.filter(i -> i.cantidadPendiente() > 0)
				.map(i -> new ItemDespachoRequest(i.medicamentoId(), i.cantidadPendiente()))
				.toList();
	}

	private Medicamento buscarMedicamento(String idOCodigo) {
		return medicamentoRepository.findById(idOCodigo)
				.or(() -> medicamentoRepository.findByCodigoIgnoreCase(idOCodigo))
				.orElseThrow(() -> new RecursoNoEncontradoException("Medicamento no encontrado: " + idOCodigo));
	}

	private static boolean coincideMedicamento(String a, String b) {
		return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
	}
}

