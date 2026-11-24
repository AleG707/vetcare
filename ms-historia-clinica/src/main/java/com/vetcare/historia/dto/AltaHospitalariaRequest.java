package com.vetcare.historia.dto;

import java.time.LocalDateTime;

/**
 * Alta hospitalaria (HU-049).
 */
public record AltaHospitalariaRequest(
		LocalDateTime fechaAlta,
		String observacionesAlta) {
}

