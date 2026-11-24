package com.vetcare.facturacion.repository;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.vetcare.facturacion.model.Tarifa;
import com.vetcare.facturacion.model.TipoServicioTarifa;

public interface TarifaRepository extends MongoRepository<Tarifa, String> {

	Optional<Tarifa> findByServicio(TipoServicioTarifa servicio);
}

