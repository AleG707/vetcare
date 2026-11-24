package com.vetcare.agenda;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication(scanBasePackages = { "com.vetcare.agenda", "com.vetcare.common" })
public class MsAgendaApplication {

	public static void main(String[] args) {
		SpringApplication.run(MsAgendaApplication.class, args);
	}
}

