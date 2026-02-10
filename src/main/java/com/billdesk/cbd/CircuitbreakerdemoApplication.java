package com.billdesk.cbd;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class CircuitbreakerdemoApplication {

	public static void main(String[] args) {
		SpringApplication.run(CircuitbreakerdemoApplication.class, args);
	}

}
