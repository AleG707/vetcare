package com.vetcare.farmacia.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vetcare.common.auditoria.AuditoriaService;
import com.vetcare.common.exception.ConflictoException;
import com.vetcare.common.exception.ReglaNegocioException;
import com.vetcare.common.exception.ValidacionException;
import com.vetcare.farmacia.client.HistoriaClinicaClient;
import com.vetcare.farmacia.client.HistoriaClinicaClient.ItemFormulaRemota;
import com.vetcare.farmacia.client.HistoriaClinicaClient.VigenciaFormulaRemota;
import com.vetcare.farmacia.dto.DespacharFormulaRequest;
import com.vetcare.farmacia.dto.DespacharFormulaRequest.ItemDespachoRequest;
import com.vetcare.farmacia.dto.DespachoResponse;
import com.vetcare.farmacia.dto.LoteRequest;
import com.vetcare.farmacia.dto.MedicamentoResponse;
import com.vetcare.farmacia.model.Despacho;
import com.vetcare.farmacia.model.Lote;
import com.vetcare.farmacia.model.Medicamento;
import com.vetcare.farmacia.repository.DespachoRepository;
import com.vetcare.farmacia.repository.LoteRepository;
import com.vetcare.farmacia.repository.MedicamentoRepository;
import com.vetcare.farmacia.repository.MovimientoInventarioRepository;
import com.vetcare.farmacia.repository.OrdenCompraRepository;
import com.vetcare.farmacia.repository.ProveedorRepository;

/**
 * Pruebas unitarias de RN-02 (no despachar sin fórmula vigente) y RN-04 (control de inventario FEFO, stock nunca
 * negativo y alertas de stock mínimo) (HU-051 a HU-056, HU-077).
 */
@ExtendWith(MockitoExtension.class)
class FarmaciaServiceTest {

	@Mock
	private MedicamentoRepository medicamentoRepository;

	@Mock
	private LoteRepository loteRepository;

	@Mock
	private MovimientoInventarioRepository movimientoRepository;

	@Mock
	private DespachoRepository despachoRepository;

	@Mock
	private ProveedorRepository proveedorRepository;

	@Mock
	private OrdenCompraRepository ordenCompraRepository;

	@Mock
	private HistoriaClinicaClient historiaClient;

	@Mock
	private AuditoriaService auditoriaService;

	@InjectMocks
	private FarmaciaService farmaciaService;

	private Medicamento amoxicilina;

	@BeforeEach
	void setUp() {
		amoxicilina = Medicamento.builder()
				.id("MED-001")
				.codigo("MED-001")
				.nombre("Amoxicilina 250 mg")
				.presentacion("Tableta")
				.precio(new BigDecimal("3500"))
				.stockMinimo(20)
				.stockTotal(25)
				.build();
	}

	@Test
	void despacharConFormulaVigenteDescuentaFefoYAlertaStockMinimo() {
		// HU-053 Escenario: Despacho válido (RN-02 y RN-04 FEFO)
		// HU-054 Escenario: Alerta de stock
		VigenciaFormulaRemota formulaVigente = new VigenciaFormulaRemota(
				"F-010",
				"MASC-001",
				"Max",
				true,
				"VIGENTE",
				null,
				List.of(new ItemFormulaRemota("MED-001", "Amoxicilina 250 mg", 14, 0)));
		when(historiaClient.consultarVigenciaFormula("F-010")).thenReturn(formulaVigente);
		when(medicamentoRepository.findById("MED-001")).thenReturn(Optional.of(amoxicilina));

		Lote loteVencePrimero = Lote.builder()
				.id("L-1")
				.medicamentoId("MED-001")
				.numeroLote("L-100")
				.cantidad(10)
				.fechaVencimiento(LocalDate.now().plusDays(15))
				.build();
		Lote loteVenceDespues = Lote.builder()
				.id("L-2")
				.medicamentoId("MED-001")
				.numeroLote("L-200")
				.cantidad(15)
				.fechaVencimiento(LocalDate.now().plusDays(180))
				.build();
		when(loteRepository.findByMedicamentoIdOrderByFechaVencimientoAsc("MED-001"))
				.thenReturn(List.of(loteVencePrimero, loteVenceDespues));
		when(despachoRepository.save(any(Despacho.class))).thenAnswer(inv -> {
			Despacho d = inv.getArgument(0);
			d.setId("DESP-01");
			return d;
		});

		DespacharFormulaRequest req = new DespacharFormulaRequest(
				"F-010", List.of(new ItemDespachoRequest("MED-001", 14)));
		DespachoResponse resp = farmaciaService.despachar(req);

		// Descontó 10 del lote que vence primero (quedó en 0) y 4 del segundo (quedó en 11)
		assertEquals(0, loteVencePrimero.getCantidad());
		assertEquals(11, loteVenceDespues.getCantidad());
		assertEquals(11, amoxicilina.getStockTotal());
		assertEquals(2, resp.items().size());

		// El stock quedó en 11 (<= mínimo 20): aparece en las alertas de stock mínimo
		when(medicamentoRepository.findAll()).thenReturn(List.of(amoxicilina));
		List<MedicamentoResponse> alertas = farmaciaService.listarAlertasStock();
		assertEquals(1, alertas.size());
		assertTrue(alertas.get(0).alertaStock());
	}

	@Test
	void despacharConFormulaVencidaResponde422() {
		// HU-053 Escenario: Fórmula no vigente (RN-02)
		VigenciaFormulaRemota vencida = new VigenciaFormulaRemota(
				"F-010", "MASC-001", "Max", false, "VENCIDA", "No vigente: Vencida", List.of());
		when(historiaClient.consultarVigenciaFormula("F-010")).thenReturn(vencida);

		DespacharFormulaRequest req = new DespacharFormulaRequest(
				"F-010", List.of(new ItemDespachoRequest("MED-001", 14)));

		ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> farmaciaService.despachar(req));
		assertEquals("No se puede despachar sin fórmula vigente", ex.getMessage());
		verify(loteRepository, never()).save(any());
	}

	@Test
	void despacharCantidadMayorALaFormuladaResponde422() {
		// HU-053 Escenario: Cantidad mayor a la formulada (RN-02)
		VigenciaFormulaRemota formulaVigente = new VigenciaFormulaRemota(
				"F-010",
				"MASC-001",
				"Max",
				true,
				"VIGENTE",
				null,
				List.of(new ItemFormulaRemota("MED-001", "Amoxicilina 250 mg", 14, 0)));
		when(historiaClient.consultarVigenciaFormula("F-010")).thenReturn(formulaVigente);

		DespacharFormulaRequest req = new DespacharFormulaRequest(
				"F-010", List.of(new ItemDespachoRequest("MED-001", 20)));

		assertThrows(ReglaNegocioException.class, () -> farmaciaService.despachar(req));
		verify(loteRepository, never()).save(any());
	}

	@Test
	void despacharConStockInsuficienteResponde409SinModificarInventario() {
		// HU-053 Escenario: Stock insuficiente (RN-04)
		VigenciaFormulaRemota formulaVigente = new VigenciaFormulaRemota(
				"F-010",
				"MASC-001",
				"Max",
				true,
				"VIGENTE",
				null,
				List.of(new ItemFormulaRemota("MED-001", "Amoxicilina 250 mg", 14, 0)));
		when(historiaClient.consultarVigenciaFormula("F-010")).thenReturn(formulaVigente);

		amoxicilina.setStockTotal(10);
		Lote loteUnico = Lote.builder()
				.id("L-1")
				.medicamentoId("MED-001")
				.numeroLote("L-100")
				.cantidad(10)
				.fechaVencimiento(LocalDate.now().plusDays(60))
				.build();
		when(medicamentoRepository.findById("MED-001")).thenReturn(Optional.of(amoxicilina));
		when(loteRepository.findByMedicamentoIdOrderByFechaVencimientoAsc("MED-001")).thenReturn(List.of(loteUnico));

		DespacharFormulaRequest req = new DespacharFormulaRequest(
				"F-010", List.of(new ItemDespachoRequest("MED-001", 14)));

		ConflictoException ex = assertThrows(ConflictoException.class, () -> farmaciaService.despachar(req));
		assertEquals("Stock insuficiente", ex.getMessage());
		assertEquals(10, loteUnico.getCantidad());
		assertEquals(10, amoxicilina.getStockTotal());
		verify(loteRepository, never()).save(any());
		verify(medicamentoRepository, never()).save(any());
	}

	@Test
	void registrarLoteVencidoResponde400() {
		// HU-052 Escenario: Lote vencido (RN-04)
		LoteRequest vencido = new LoteRequest("L-999", 50, LocalDate.now().minusDays(1));
		ValidacionException ex = assertThrows(ValidacionException.class,
				() -> farmaciaService.registrarLote("MED-001", vencido));
		assertEquals("Lote vencido", ex.getMessage());
	}
}

