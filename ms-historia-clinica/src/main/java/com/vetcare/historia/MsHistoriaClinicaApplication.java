package com.vetcare.historia;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = { "com.vetcare.historia", "com.vetcare.common" })
public class MsHistoriaClinicaApplication {

	public static void main(String[] args) {
		SpringApplication.run(MsHistoriaClinicaApplication.class, args);
	}
}

