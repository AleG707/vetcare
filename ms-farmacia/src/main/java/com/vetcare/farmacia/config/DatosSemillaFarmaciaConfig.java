package com.vetcare.farmacia.config;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.vetcare.farmacia.model.EstadoOrdenCompra;
import com.vetcare.farmacia.model.Lote;
import com.vetcare.farmacia.model.Medicamento;
import com.vetcare.farmacia.model.MovimientoInventario;
import com.vetcare.farmacia.model.OrdenCompra;
import com.vetcare.farmacia.model.OrdenCompra.ItemOrdenCompra;
import com.vetcare.farmacia.model.Proveedor;
import com.vetcare.farmacia.model.TipoMovimiento;
import com.vetcare.farmacia.repository.LoteRepository;
import com.vetcare.farmacia.repository.MedicamentoRepository;
import com.vetcare.farmacia.repository.MovimientoInventarioRepository;
import com.vetcare.farmacia.repository.OrdenCompraRepository;
import com.vetcare.farmacia.repository.ProveedorRepository;

/**
 * Datos semilla de ms-farmacia: 5 medicamentos con lotes (incluyendo alertas de stock y lotes por vencer) y
 * 1 proveedor enlazado al usuario proveedor@vetcare.com.
 */
@Configuration
public class DatosSemillaFarmaciaConfig {

	private static final Logger log = LoggerFactory.getLogger(DatosSemillaFarmaciaConfig.class);

	@Bean
	@ConditionalOnProperty(name = "app.datos-semilla", havingValue = "true", matchIfMissing = true)
	CommandLineRunner cargarDatosSemillaFarmacia(
			MedicamentoRepository medicamentoRepository,
			LoteRepository loteRepository,
			MovimientoInventarioRepository movimientoRepository,
			ProveedorRepository proveedorRepository,
			OrdenCompraRepository ordenCompraRepository) {
		return args -> {
			if (medicamentoRepository.count() == 0) {
				LocalDate hoy = LocalDate.now();
				LocalDateTime ahora = LocalDateTime.now();

				medicamentoRepository.saveAll(List.of(
						Medicamento.builder()
								.id("MED-001")
								.codigo("MED-001")
								.nombre("Amoxicilina 250 mg")
								.presentacion("Caja x 30 tabletas")
								.precio(new BigDecimal("3500"))
								.stockMinimo(20)
								.stockTotal(65)
								.build(),
						Medicamento.builder()
								.id("MED-002")
								.codigo("MED-002")
								.nombre("Meloxicam 2 mg")
								.presentacion("Blíster x 10 tabletas")
								.precio(new BigDecimal("4200"))
								.stockMinimo(15)
								.stockTotal(40)
								.build(),
						Medicamento.builder()
								.id("MED-003")
								.codigo("MED-003")
								.nombre("Cefalexina 500 mg")
								.presentacion("Caja x 20 cápsulas")
								.precio(new BigDecimal("4800"))
								.stockMinimo(20)
								.stockTotal(30)
								.build(),
						Medicamento.builder()
								.id("MED-004")
								.codigo("MED-004")
								.nombre("Prednisolona 5 mg")
								.presentacion("Blíster x 10 tabletas")
								.precio(new BigDecimal("2800"))
								.stockMinimo(20)
								.stockTotal(12)
								.build(),
						Medicamento.builder()
								.id("MED-005")
								.codigo("MED-005")
								.nombre("Solución Hartmann 500 ml")
								.presentacion("Frasco x 500 ml")
								.precio(new BigDecimal("12000"))
								.stockMinimo(10)
								.stockTotal(8)
								.build()));

				loteRepository.saveAll(List.of(
						Lote.builder()
								.id("LOTE-101")
								.medicamentoId("MED-001")
								.medicamentoNombre("Amoxicilina 250 mg")
								.numeroLote("L-101")
								.cantidad(15)
								.fechaVencimiento(hoy.plusDays(20))
								.build(),
						Lote.builder()
								.id("LOTE-102")
								.medicamentoId("MED-001")
								.medicamentoNombre("Amoxicilina 250 mg")
								.numeroLote("L-102")
								.cantidad(50)
								.fechaVencimiento(hoy.plusDays(300))
								.build(),
						Lote.builder()
								.id("LOTE-201")
								.medicamentoId("MED-002")
								.medicamentoNombre("Meloxicam 2 mg")
								.numeroLote("L-201")
								.cantidad(40)
								.fechaVencimiento(hoy.plusDays(240))
								.build(),
						Lote.builder()
								.id("LOTE-301")
								.medicamentoId("MED-003")
								.medicamentoNombre("Cefalexina 500 mg")
								.numeroLote("L-301")
								.cantidad(30)
								.fechaVencimiento(hoy.plusDays(210))
								.build(),
						Lote.builder()
								.id("LOTE-401")
								.medicamentoId("MED-004")
								.medicamentoNombre("Prednisolona 5 mg")
								.numeroLote("L-401")
								.cantidad(12)
								.fechaVencimiento(hoy.plusDays(150))
								.build(),
						Lote.builder()
								.id("LOTE-501")
								.medicamentoId("MED-005")
								.medicamentoNombre("Solución Hartmann 500 ml")
								.numeroLote("L-501")
								.cantidad(8)
								.fechaVencimiento(hoy.plusDays(180))
								.build()));

				movimientoRepository.saveAll(List.of(
						MovimientoInventario.builder()
								.medicamentoId("MED-001")
								.loteId("LOTE-101")
								.numeroLote("L-101")
								.tipo(TipoMovimiento.ENTRADA)
								.cantidad(15)
								.saldo(15)
								.responsable("Diana Torres (Farmacia)")
								.fecha(ahora.minusDays(10))
								.referencia("Inventario inicial L-101")
								.build(),
						MovimientoInventario.builder()
								.medicamentoId("MED-001")
								.loteId("LOTE-102")
								.numeroLote("L-102")
								.tipo(TipoMovimiento.ENTRADA)
								.cantidad(50)
								.saldo(65)
								.responsable("Diana Torres (Farmacia)")
								.fecha(ahora.minusDays(5))
								.referencia("Ingreso lote L-102")
								.build(),
						MovimientoInventario.builder()
								.medicamentoId("MED-002")
								.loteId("LOTE-201")
								.numeroLote("L-201")
								.tipo(TipoMovimiento.ENTRADA)
								.cantidad(40)
								.saldo(40)
								.responsable("Diana Torres (Farmacia)")
								.fecha(ahora.minusDays(7))
								.referencia("Inventario inicial L-201")
								.build()));

				log.info("Datos semilla: 5 medicamentos y 6 lotes creados en ms-farmacia");
			}

			if (proveedorRepository.count() == 0) {
				proveedorRepository.save(Proveedor.builder()
						.id("PROV-001")
						.nit("900123456-7")
						.nombre("VetFarma Distribuciones S.A.S.")
						.contacto("Ricardo Mendoza")
						.telefono("3105556677")
						.correo("proveedor@vetcare.com")
						.activo(true)
						.build());

				ordenCompraRepository.save(OrdenCompra.builder()
						.id("OC-0001")
						.numero("OC-0001")
						.proveedorId("PROV-001")
						.proveedorNombre("VetFarma Distribuciones S.A.S.")
						.items(List.of(
								ItemOrdenCompra.builder()
										.medicamentoId("MED-004")
										.medicamentoNombre("Prednisolona 5 mg")
										.cantidadSolicitada(28)
										.cantidadRecibida(0)
										.build(),
								ItemOrdenCompra.builder()
										.medicamentoId("MED-005")
										.medicamentoNombre("Solución Hartmann 500 ml")
										.cantidadSolicitada(12)
										.cantidadRecibida(0)
										.build()))
						.estado(EstadoOrdenCompra.ENVIADA)
						.fechaCreacion(LocalDateTime.now().minusDays(1))
						.build());
				log.info("Datos semilla: proveedor PROV-001 y orden de compra OC-0001 creados");
			}
		};
	}
}

