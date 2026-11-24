package com.vetcare.farmacia;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = { "com.vetcare.farmacia", "com.vetcare.common" })
public class MsFarmaciaApplication {

	public static void main(String[] args) {
		SpringApplication.run(MsFarmaciaApplication.class, args);
	}
}

