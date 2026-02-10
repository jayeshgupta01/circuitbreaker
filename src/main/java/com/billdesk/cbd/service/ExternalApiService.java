package com.billdesk.cbd.service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.stereotype.Service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;

@Service
public class ExternalApiService {

	@Autowired
	private DiscoveryClient discoveryClient;

	private static final String SERVICE_ID = "serverapp1";
	private static final String BREAKER_NAME = "externalServiceBreaker";

	@CircuitBreaker(name = BREAKER_NAME, fallbackMethod = "fallbackCall")
	public String callExternalService() {
		System.out.println("----------------------------------------------------------------");
		System.out.println("Request Initiated at: " + LocalDateTime.now());
		System.out.println("Attempting to call external service protected by Circuit Breaker...");

		try {
			// 1. Resolve IP/Port using Consul
			List<ServiceInstance> instances = discoveryClient.getInstances(SERVICE_ID);

			if (instances == null || instances.isEmpty()) {
				System.out.println("Discovery Failed: No instances found in Consul for " + SERVICE_ID);
				throw new RuntimeException("No instances found for service: " + SERVICE_ID);
			}

			URI uri = instances.get(0).getUri();
			String urlString = uri.toString() + "/data";
			System.out.println("Resolved URL via Consul: " + urlString);

			// 2. Make the call using HttpURLConnection
			URL url = new URL(urlString);
			HttpURLConnection connection = (HttpURLConnection) url.openConnection();
			connection.setRequestMethod("GET");
			connection.setConnectTimeout(2000);
			connection.setReadTimeout(2000);

			int responseCode = connection.getResponseCode();

			if (responseCode == HttpURLConnection.HTTP_OK) {
				System.out.println("External Service Call Successful. HTTP 200 OK.");

				BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
				String inputLine;
				StringBuilder content = new StringBuilder();
				while ((inputLine = in.readLine()) != null) {
					content.append(inputLine);
				}
				in.close();
				return content.toString();
			} else {
				System.out.println("External Service returned error code: " + responseCode);
				throw new RuntimeException("External service returned HTTP " + responseCode);
			}

		} catch (Exception e) {
			// IMPORTANT: This print statement proves the method logic FAILED
			System.out.println("Exception caught in main logic: " + e.getMessage());
			System.out.println("Re-throwing exception so Circuit Breaker can record the failure...");
			// We must re-throw; otherwise, Resilience4j thinks the call was successful!
			throw new RuntimeException("Failed to call external service", e);
		}
	}

	/**
	 * Fallback method
	 */
	public String fallbackCall(Throwable t) {
		System.out.println("!!! FALLBACK TRIGGERED !!!");
		System.out.println("Reason: " + t.getMessage());

		// This helps identify if it's an OPEN circuit or just a single timeout
		if (t.getMessage().contains("CircuitBreaker is OPEN")) {
			System.out.println("Circuit State: OPEN (Requests are being blocked immediately)");
		} else {
			System.out.println("Circuit State: LIKELY CLOSED/HALF-OPEN (Call was attempted but failed)");
		}
		System.out.println("Returning default fallback response.");
		System.out.println("----------------------------------------------------------------");

		return "Fallback response: The external service is currently unavailable. (Reason: " + t.getMessage() + ")";
	}
}