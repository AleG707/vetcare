package com.vetcare.facturacion.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vetcare.common.auditoria.AuditoriaService;
import com.vetcare.common.exception.ValidacionException;
import com.vetcare.facturacion.client.ServiciosRemotosFacturacionClient;
import com.vetcare.facturacion.client.ServiciosRemotosFacturacionClient.DatosMascotaFactura;
import com.vetcare.facturacion.client.ServiciosRemotosFacturacionClient.ItemDespachoPendiente;
import com.vetcare.facturacion.client.ServiciosRemotosFacturacionClient.ItemHistoriaPendiente;
import com.vetcare.facturacion.dto.FacturacionDtos.AnularFacturaRequest;
import com.vetcare.facturacion.dto.FacturacionDtos.FacturaResponse;
import com.vetcare.facturacion.dto.FacturacionDtos.GenerarFacturaRequest;
import com.vetcare.facturacion.dto.FacturacionDtos.RegistrarPagoRequest;
import com.vetcare.facturacion.model.EstadoFactura;
import com.vetcare.facturacion.model.Factura;
import com.vetcare.facturacion.model.MedioPago;
import com.vetcare.facturacion.model.Tarifa;
import com.vetcare.facturacion.model.TipoServicioTarifa;
import com.vetcare.facturacion.repository.CajaRepository;
import com.vetcare.facturacion.repository.FacturaRepository;
import com.vetcare.facturacion.repository.TarifaRepository;

/**
 * Pruebas unitarias de facturación consolidada, no doble facturación, pagos mixtos y anulación
 * (HU-061, HU-064, HU-065, HU-068, HU-077).
 */
@ExtendWith(MockitoExtension.class)
class FacturacionServiceTest {

	@Mock
	private TarifaRepository tarifaRepository;

	@Mock
	private FacturaRepository facturaRepository;

	@Mock
	private CajaRepository cajaRepository;

	@Mock
	private ServiciosRemotosFacturacionClient remotosClient;

	@Mock
	private AuditoriaService auditoriaService;

	@InjectMocks
	private FacturacionService facturacionService;

	@BeforeEach
	void setUp() {
	}

	@Test
	void generarFacturaConsolidadaYExcluyeItemsYaFacturados() {
		// HU-061 Escenario: Factura consolidada
		// HU-061 Escenario: Ítem ya facturado
		when(remotosClient.obtenerMascota("MASC-001")).thenReturn(
				new DatosMascotaFactura("MASC-001", "M-0001", "Max", "P-001", "María Gómez", "m@v.com"));

		when(remotosClient.obtenerPendientesHistoria("MASC-001")).thenReturn(List.of(
				new ItemHistoriaPendiente("CONS-001", "MASC-001", "CONSULTA", "Consulta general", 1),
				new ItemHistoriaPendiente("CONS-YA-FACT", "MASC-001", "CONSULTA", "Consulta anterior", 1),
				new ItemHistoriaPendiente("LAB-001", "MASC-001", "EXAMEN", "Hemograma", 1),
				new ItemHistoriaPendiente("HOSP-001", "MASC-001", "HOSPITALIZACION_DIA", "Hospitalización", 3)));
		when(remotosClient.obtenerPendientesFarmacia("MASC-001")).thenReturn(List.of(
				new ItemDespachoPendiente("DESP-001", "FORM-001", "MASC-001", new BigDecimal("21000"), List.of())));
		when(remotosClient.obtenerPendientesAgenda("MASC-001")).thenReturn(List.of());

		// CONS-YA-FACT ya aparece en una factura activa: debe excluirse (no facturar dos veces)
		when(facturaRepository.buscarFacturasActivasPorReferenciaItem("CONS-YA-FACT"))
				.thenReturn(List.of(Factura.builder().id("FV-PREV").build()));
		when(facturaRepository.buscarFacturasActivasPorReferenciaItem("CONS-001")).thenReturn(List.of());
		when(facturaRepository.buscarFacturasActivasPorReferenciaItem("LAB-001")).thenReturn(List.of());
		when(facturaRepository.buscarFacturasActivasPorReferenciaItem("HOSP-001")).thenReturn(List.of());
		when(facturaRepository.buscarFacturasActivasPorReferenciaItem("DESP-001")).thenReturn(List.of());

		when(tarifaRepository.findByServicio(TipoServicioTarifa.CONSULTA)).thenReturn(Optional.of(
				Tarifa.builder().servicio(TipoServicioTarifa.CONSULTA).precio(new BigDecimal("55000")).build()));
		when(tarifaRepository.findByServicio(TipoServicioTarifa.EXAMEN)).thenReturn(Optional.of(
				Tarifa.builder().servicio(TipoServicioTarifa.EXAMEN).precio(new BigDecimal("45000")).build()));
		when(tarifaRepository.findByServicio(TipoServicioTarifa.HOSPITALIZACION_DIA)).thenReturn(Optional.of(
				Tarifa.builder().servicio(TipoServicioTarifa.HOSPITALIZACION_DIA).precio(new BigDecimal("80000")).build()));

		when(facturaRepository.count()).thenReturn(0L);
		when(facturaRepository.save(any(Factura.class))).thenAnswer(inv -> {
			Factura f = inv.getArgument(0);
			f.setId("FACT-001");
			return f;
		});

		FacturaResponse factura = facturacionService.generarFactura(new GenerarFacturaRequest("MASC-001", null));

		// Incluye los 4 conceptos pendientes (CONS-001, LAB-001, HOSP-001 x3, DESP-001) y excluyó CONS-YA-FACT
		assertEquals(4, factura.items().size());
		// Total: 55.000 + 45.000 + (3 * 80.000) + 21.000 = 361.000
		assertEquals(new BigDecimal("361000"), factura.total());
		assertEquals(EstadoFactura.PENDIENTE, factura.estado());
		verify(remotosClient).marcarFacturadoHistoria("CONS-001", true);
		verify(remotosClient).marcarFacturadoHistoria("LAB-001", true);
		verify(remotosClient).marcarFacturadoHistoria("HOSP-001", true);
		verify(remotosClient).marcarFacturadoFarmacia("DESP-001", true);
	}

	@Test
	void registrarPagoMixtoPasaFacturaAPagadaYRechazaAbonoMayorAlSaldo() {
		// HU-064 Escenario: Pago mixto
		// HU-068 Escenario: Abono mayor al saldo
		Factura factura = Factura.builder()
				.id("FACT-010")
				.numero("FV-0010")
				.mascotaId("MASC-001")
				.mascotaNombre("Max")
				.subtotal(new BigDecimal("150000"))
				.total(new BigDecimal("150000"))
				.estado(EstadoFactura.PENDIENTE)
				.pagos(new ArrayList<>())
				.build();

		when(facturaRepository.findById("FACT-010")).thenReturn(Optional.of(factura));
		when(facturaRepository.save(any(Factura.class))).thenAnswer(inv -> inv.getArgument(0));

		// Primer pago: $100.000 en efectivo -> sigue PENDIENTE con saldo $50.000
		FacturaResponse trasEfectivo = facturacionService.registrarPago(
				"FACT-010", new RegistrarPagoRequest(MedioPago.EFECTIVO, new BigDecimal("100000")));
		assertEquals(EstadoFactura.PENDIENTE, trasEfectivo.estado());
		assertEquals(new BigDecimal("50000"), trasEfectivo.saldoPendiente());

		// Intento de abonar $60.000 cuando el saldo es $50.000 -> 400
		assertThrows(ValidacionException.class, () -> facturacionService.registrarPago(
				"FACT-010", new RegistrarPagoRequest(MedioPago.TARJETA, new BigDecimal("60000"))));

		// Segundo pago: $50.000 con tarjeta -> pasa a PAGADA
		FacturaResponse trasTarjeta = facturacionService.registrarPago(
				"FACT-010", new RegistrarPagoRequest(MedioPago.TARJETA, new BigDecimal("50000")));
		assertEquals(EstadoFactura.PAGADA, trasTarjeta.estado());
		assertEquals(BigDecimal.ZERO, trasTarjeta.saldoPendiente());
	}

	@Test
	void anularFacturaExigeMotivoYDevuelveItemsAPendientes() {
		// HU-065 Escenario: Anular factura
		Factura factura = Factura.builder()
				.id("FACT-010")
				.numero("FV-0010")
				.fechaEmision(LocalDateTime.now())
				.estado(EstadoFactura.PAGADA)
				.items(List.of(Factura.ItemFactura.builder()
						.tipo(TipoServicioTarifa.CONSULTA)
						.referenciaId("CONS-001")
						.descripcion("Consulta")
						.cantidad(1)
						.valorUnitario(new BigDecimal("55000"))
						.subtotal(new BigDecimal("55000"))
						.build()))
				.total(new BigDecimal("55000"))
				.build();

		when(facturaRepository.findById("FACT-010")).thenReturn(Optional.of(factura));
		when(facturaRepository.save(any(Factura.class))).thenAnswer(inv -> inv.getArgument(0));

		FacturaResponse anulada = facturacionService.anularFactura(
				"FACT-010", new AnularFacturaRequest("Error en datos del cliente"));

		assertEquals(EstadoFactura.ANULADA, anulada.estado());
		verify(remotosClient).marcarFacturadoHistoria("CONS-001", false);
	}
}

