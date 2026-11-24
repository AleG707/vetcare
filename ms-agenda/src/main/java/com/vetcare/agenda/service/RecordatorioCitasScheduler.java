package com.vetcare.agenda.service;

import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.vetcare.agenda.model.Cita;
import com.vetcare.agenda.model.EstadoCita;
import com.vetcare.agenda.repository.CitaRepository;
import com.vetcare.common.auditoria.AuditoriaService;

/**
 * Tarea programada para recordar las citas confirmadas 24 horas antes (HU-030).
 */
@Component
public class RecordatorioCitasScheduler {

	private static final Logger log = LoggerFactory.getLogger(RecordatorioCitasScheduler.class);

	private final CitaRepository citaRepository;
	private final AuditoriaService auditoriaService;

	public RecordatorioCitasScheduler(CitaRepository citaRepository, AuditoriaService auditoriaService) {
		this.citaRepository = citaRepository;
		this.auditoriaService = auditoriaService;
	}

	@Scheduled(cron = "${app.recordatorios.cron:0 0 8 * * *}")
	public int enviarRecordatorios24Horas() {
		LocalDate manana = LocalDate.now().plusDays(1);
		List<Cita> citas = citaRepository.findByFechaAndEstadoAndRecordatorioEnviadoFalse(manana,
				EstadoCita.CONFIRMADA);
		for (Cita cita : citas) {
			log.info("Recordatorio 24h enviado a {} ({}): Cita de {} el {} a las {} con {}",
					cita.getPropietarioNombre(), cita.getPropietarioCorreo(), cita.getMascotaNombre(),
					cita.getFecha(), cita.getHora(), cita.getVeterinarioNombre());
			cita.setRecordatorioEnviado(true);
			citaRepository.save(cita);
			auditoriaService.registrar("RECORDATORIO_CITA", cita.getId(),
					"Recordatorio enviado a " + cita.getPropietarioCorreo());
		}
		return citas.size();
	}
}

