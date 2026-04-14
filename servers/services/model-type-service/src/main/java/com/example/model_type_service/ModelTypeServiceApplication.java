package com.example.model_type_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@EnableDiscoveryClient
@SpringBootApplication
public class ModelTypeServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(ModelTypeServiceApplication.class, args);
	}

}
