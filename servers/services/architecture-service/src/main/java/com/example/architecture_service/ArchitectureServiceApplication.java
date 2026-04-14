package com.example.architecture_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@EnableDiscoveryClient
@SpringBootApplication
public class ArchitectureServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(ArchitectureServiceApplication.class, args);
	}

}
