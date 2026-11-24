package com.vetcare.facturacion.config;

import java.math.BigDecimal;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.vetcare.facturacion.model.Tarifa;
import com.vetcare.facturacion.model.TipoServicioTarifa;
import com.vetcare.facturacion.repository.TarifaRepository;

/**
 * Datos semilla de ms-facturacion: tarifas de consulta, examen de laboratorio, día de hospitalización y peluquería.
 */
@Configuration
public class DatosSemillaFacturacionConfig {

	private static final Logger log = LoggerFactory.getLogger(DatosSemillaFacturacionConfig.class);

	@Bean
	@ConditionalOnProperty(name = "app.datos-semilla", havingValue = "true", matchIfMissing = true)
	CommandLineRunner cargarDatosSemillaFacturacion(TarifaRepository tarifaRepository) {
		return args -> {
			if (tarifaRepository.count() == 0) {
				tarifaRepository.saveAll(List.of(
						Tarifa.builder()
								.id("TAR-CONSULTA")
								.servicio(TipoServicioTarifa.CONSULTA)
								.descripcion("Consulta médica veterinaria general")
								.precio(new BigDecimal("55000"))
								.ivaPct(BigDecimal.ZERO)
								.build(),
						Tarifa.builder()
								.id("TAR-EXAMEN")
								.servicio(TipoServicioTarifa.EXAMEN)
								.descripcion("Examen clínico de laboratorio")
								.precio(new BigDecimal("45000"))
								.ivaPct(BigDecimal.ZERO)
								.build(),
						Tarifa.builder()
								.id("TAR-HOSP-DIA")
								.servicio(TipoServicioTarifa.HOSPITALIZACION_DIA)
								.descripcion("Día de hospitalización e internación en cubículo")
								.precio(new BigDecimal("80000"))
								.ivaPct(BigDecimal.ZERO)
								.build(),
						Tarifa.builder()
								.id("TAR-PELUQUERIA")
								.servicio(TipoServicioTarifa.PELUQUERIA)
								.descripcion("Servicio de baño medicado y estética")
								.precio(new BigDecimal("40000"))
								.ivaPct(new BigDecimal("19"))
								.build()));
				log.info("Datos semilla: 4 tarifas creadas en ms-facturacion");
			}
		};
	}
}

