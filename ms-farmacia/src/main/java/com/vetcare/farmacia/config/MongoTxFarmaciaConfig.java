package com.vetcare.farmacia.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.MongoTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * Activa MongoTransactionManager en ms-farmacia para despachos y recepciones atómicos en MongoDB Atlas.
 */
@Configuration
@EnableTransactionManagement
public class MongoTxFarmaciaConfig {

	@Bean
	MongoTransactionManager transactionManager(MongoDatabaseFactory dbFactory) {
		return new MongoTransactionManager(dbFactory);
	}
}

