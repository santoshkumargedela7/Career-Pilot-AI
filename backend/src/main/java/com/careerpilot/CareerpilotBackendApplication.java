package com.careerpilot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@org.springframework.boot.context.properties.ConfigurationPropertiesScan
public class CareerpilotBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(CareerpilotBackendApplication.class, args);
	}

}
