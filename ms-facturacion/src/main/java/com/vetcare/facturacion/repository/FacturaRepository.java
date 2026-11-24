package com.vetcare.facturacion.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import com.vetcare.facturacion.model.EstadoFactura;
import com.vetcare.facturacion.model.Factura;

public interface FacturaRepository extends MongoRepository<Factura, String> {

	List<Factura> findByMascotaIdOrderByFechaEmisionDesc(String mascotaId);

	List<Factura> findByEstadoOrderByFechaEmisionDesc(EstadoFactura estado);

	List<Factura> findByEstadoAndMascotaIdOrderByFechaEmisionDesc(EstadoFactura estado, String mascotaId);

	List<Factura> findByPropietarioIdOrderByFechaEmisionDesc(String propietarioId);

	List<Factura> findByFechaEmisionBetween(LocalDateTime desde, LocalDateTime hasta);

	@Query("{ 'items.referenciaId': ?0, 'estado': { '$ne': 'ANULADA' } }")
	List<Factura> buscarFacturasActivasPorReferenciaItem(String referenciaId);
}

