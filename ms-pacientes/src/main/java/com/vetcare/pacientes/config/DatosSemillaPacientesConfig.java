package com.vetcare.pacientes.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.vetcare.common.security.Rol;
import com.vetcare.pacientes.model.EstadoMascota;
import com.vetcare.pacientes.model.Mascota;
import com.vetcare.pacientes.model.Propietario;
import com.vetcare.pacientes.model.Usuario;
import com.vetcare.pacientes.repository.MascotaRepository;
import com.vetcare.pacientes.repository.PropietarioRepository;
import com.vetcare.pacientes.repository.UsuarioRepository;

/**
 * Datos semilla de ms-pacientes: 10 usuarios (uno por rol), 2 propietarios y 3 mascotas con IDs fijos.
 */
@Configuration
public class DatosSemillaPacientesConfig {

	private static final Logger log = LoggerFactory.getLogger(DatosSemillaPacientesConfig.class);
	private static final String CONTRASENA_SEMILLA = "Vetcare123*";

	@Bean
	@ConditionalOnProperty(name = "app.datos-semilla", havingValue = "true", matchIfMissing = true)
	CommandLineRunner cargarDatosSemillaPacientes(
			UsuarioRepository usuarioRepository,
			PropietarioRepository propietarioRepository,
			MascotaRepository mascotaRepository,
			PasswordEncoder passwordEncoder) {
		return args -> {
			if (propietarioRepository.count() == 0) {
				LocalDateTime ahora = LocalDateTime.now();
				propietarioRepository.saveAll(List.of(
						Propietario.builder()
								.id("P-001")
								.documento("1098765432")
								.nombre("María Gómez")
								.telefono("3001234567")
								.correo("propietario@vetcare.com")
								.direccion("Calle 45 # 12-34, Bucaramanga")
								.fechaRegistro(ahora)
								.build(),
						Propietario.builder()
								.id("P-002")
								.documento("1095111222")
								.nombre("Carlos Rodríguez")
								.telefono("3159876543")
								.correo("carlos.rodriguez@correo.com")
								.direccion("Carrera 27 # 50-10, Bucaramanga")
								.fechaRegistro(ahora)
								.build()));
				log.info("Datos semilla: 2 propietarios creados (P-001, P-002)");
			}

			if (mascotaRepository.count() == 0) {
				mascotaRepository.saveAll(List.of(
						Mascota.builder()
								.id("MASC-001")
								.codigo("M-0001")
								.nombre("Max")
								.especie("Canino")
								.raza("Criollo")
								.sexo("Macho")
								.fechaNacimiento(LocalDate.of(2023, 5, 10))
								.pesoKg(14.5)
								.propietarioId("P-001")
								.alergias(List.of("Penicilina"))
								.condicionesCronicas(List.of())
								.estado(EstadoMascota.ACTIVA)
								.build(),
						Mascota.builder()
								.id("MASC-002")
								.codigo("M-0002")
								.nombre("Luna")
								.especie("Canino")
								.raza("Golden Retriever")
								.sexo("Hembra")
								.fechaNacimiento(LocalDate.of(2022, 8, 20))
								.pesoKg(24.0)
								.propietarioId("P-001")
								.alergias(List.of())
								.condicionesCronicas(List.of("Dermatitis atópica"))
								.estado(EstadoMascota.ACTIVA)
								.build(),
						Mascota.builder()
								.id("MASC-003")
								.codigo("M-0003")
								.nombre("Milo")
								.especie("Felino")
								.raza("Siamés")
								.sexo("Macho")
								.fechaNacimiento(LocalDate.of(2024, 2, 15))
								.pesoKg(4.2)
								.propietarioId("P-002")
								.alergias(List.of())
								.condicionesCronicas(List.of())
								.estado(EstadoMascota.ACTIVA)
								.build()));
				log.info("Datos semilla: 3 mascotas creadas (MASC-001 Max, MASC-002 Luna, MASC-003 Milo)");
			}

			if (usuarioRepository.count() == 0) {
				String hash = passwordEncoder.encode(CONTRASENA_SEMILLA);
				usuarioRepository.saveAll(List.of(
						Usuario.builder()
								.id("U-ADMIN")
								.nombre("Bryan García (Admin)")
								.correo("admin@vetcare.com")
								.contrasenaHash(hash)
								.rol(Rol.ADMINISTRADOR)
								.activo(true)
								.build(),
						Usuario.builder()
								.id("U-RECEP")
								.nombre("Laura Martínez (Recepción)")
								.correo("recepcion@vetcare.com")
								.contrasenaHash(hash)
								.rol(Rol.RECEPCIONISTA)
								.activo(true)
								.build(),
						Usuario.builder()
								.id("V-01")
								.nombre("Dr. Andrés Pérez")
								.correo("vet@vetcare.com")
								.contrasenaHash(hash)
								.rol(Rol.VETERINARIO)
								.activo(true)
								.build(),
						Usuario.builder()
								.id("U-AUX")
								.nombre("Camila Rojas (Auxiliar)")
								.correo("auxiliar@vetcare.com")
								.contrasenaHash(hash)
								.rol(Rol.AUXILIAR)
								.activo(true)
								.build(),
						Usuario.builder()
								.id("U-LAB")
								.nombre("Jorge Ramírez (Laboratorio)")
								.correo("lab@vetcare.com")
								.contrasenaHash(hash)
								.rol(Rol.LABORATORIO)
								.activo(true)
								.build(),
						Usuario.builder()
								.id("U-FARM")
								.nombre("Diana Torres (Farmacia)")
								.correo("farmacia@vetcare.com")
								.contrasenaHash(hash)
								.rol(Rol.FARMACIA)
								.activo(true)
								.build(),
						Usuario.builder()
								.id("U-PELU")
								.nombre("Sofía Vargas (Peluquería)")
								.correo("peluqueria@vetcare.com")
								.contrasenaHash(hash)
								.rol(Rol.PELUQUERIA)
								.activo(true)
								.build(),
						Usuario.builder()
								.id("U-CAJA")
								.nombre("Mateo Castro (Caja)")
								.correo("caja@vetcare.com")
								.contrasenaHash(hash)
								.rol(Rol.CAJERO)
								.activo(true)
								.build(),
						Usuario.builder()
								.id("U-PROP")
								.nombre("María Gómez")
								.correo("propietario@vetcare.com")
								.contrasenaHash(hash)
								.rol(Rol.PROPIETARIO)
								.propietarioId("P-001")
								.activo(true)
								.build(),
						Usuario.builder()
								.id("U-PROV")
								.nombre("VetFarma Distribuciones S.A.S.")
								.correo("proveedor@vetcare.com")
								.contrasenaHash(hash)
								.rol(Rol.PROVEEDOR)
								.proveedorId("PROV-001")
								.activo(true)
								.build()));
				log.info("Datos semilla: 10 usuarios creados (contraseña: {})", CONTRASENA_SEMILLA);
			}
		};
	}
}

