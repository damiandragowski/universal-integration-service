package com.fcp.universal;

import com.fcp.universal.config.IntegrationProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(IntegrationProperties.class)
public class UniversalApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(UniversalApiApplication.class, args);
	}

}
