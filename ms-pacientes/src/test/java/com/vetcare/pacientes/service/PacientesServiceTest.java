package com.vetcare.pacientes.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vetcare.common.auditoria.AuditoriaService;
import com.vetcare.common.exception.ConflictoException;
import com.vetcare.common.exception.RecursoNoEncontradoException;
import com.vetcare.pacientes.client.ServiciosRemotosPacientesClient;
import com.vetcare.pacientes.dto.MascotaRequest;
import com.vetcare.pacientes.dto.MascotaResponse;
import com.vetcare.pacientes.dto.PropietarioRequest;
import com.vetcare.pacientes.model.EstadoMascota;
import com.vetcare.pacientes.model.Mascota;
import com.vetcare.pacientes.model.Propietario;
import com.vetcare.pacientes.repository.MascotaRepository;
import com.vetcare.pacientes.repository.PropietarioRepository;

/**
 * Pruebas unitarias de pacientes y propietarios (HU-011, HU-012, HU-077).
 */
@ExtendWith(MockitoExtension.class)
class PacientesServiceTest {

	@Mock
	private PropietarioRepository propietarioRepository;

	@Mock
	private MascotaRepository mascotaRepository;

	@Mock
	private ServiciosRemotosPacientesClient remotosClient;

	@Mock
	private AuditoriaService auditoriaService;

	@InjectMocks
	private PropietarioService propietarioService;

	@InjectMocks
	private MascotaService mascotaService;

	@Test
	void registrarPropietarioConDocumentoDuplicadoResponde409() {
		// HU-011 Escenario: Documento duplicado
		when(propietarioRepository.existsByDocumento("1098765432")).thenReturn(true);

		PropietarioRequest req = new PropietarioRequest(
				"1098765432", "María Gómez", "3001234567", "maria@vetcare.com", "Calle 45");
		ConflictoException ex = assertThrows(ConflictoException.class, () -> propietarioService.registrar(req));
		assertEquals("Propietario ya registrado", ex.getMessage());
	}

	@Test
	void registrarMascotaConPropietarioExistenteYRechazarPropietarioInexistente() {
		// HU-012 Escenario: Propietario inexistente
		when(propietarioRepository.findById("P-999")).thenReturn(Optional.empty());
		MascotaRequest reqInexistente = new MascotaRequest(
				"Max", "Canino", "Criollo", "Macho", LocalDate.of(2023, 5, 10), 14.0, "P-999", List.of(), List.of());
		RecursoNoEncontradoException ex = assertThrows(RecursoNoEncontradoException.class,
				() -> mascotaService.registrar(reqInexistente));
		assertEquals("Propietario no encontrado", ex.getMessage());

		// HU-012 Escenario: Registro de mascota
		when(propietarioRepository.findById("P-001")).thenReturn(Optional.of(
				Propietario.builder().id("P-001").nombre("María Gómez").build()));
		when(mascotaRepository.count()).thenReturn(0L);
		when(mascotaRepository.findByCodigo("M-0001")).thenReturn(Optional.empty());
		when(mascotaRepository.save(any(Mascota.class))).thenAnswer(inv -> {
			Mascota m = inv.getArgument(0);
			m.setId("MASC-001");
			return m;
		});

		MascotaRequest reqValido = new MascotaRequest(
				"Max", "Canino", "Criollo", "Macho", LocalDate.of(2023, 5, 10), 14.0, "P-001", List.of(), List.of());
		MascotaResponse creada = mascotaService.registrar(reqValido);

		assertEquals("M-0001", creada.codigo());
		assertEquals(EstadoMascota.ACTIVA, creada.estado());
	}
}

