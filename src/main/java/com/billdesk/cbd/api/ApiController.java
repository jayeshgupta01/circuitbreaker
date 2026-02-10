package com.billdesk.cbd.api;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.billdesk.cbd.service.ExternalApiService;

@RestController
public class ApiController {

	@Autowired
	private ExternalApiService externalApiService;

	@GetMapping("/invoke-remote")
	public String invoke() {
		System.out.println("Service Class: " + externalApiService.getClass().getName());
		return externalApiService.callExternalService();
	}
}