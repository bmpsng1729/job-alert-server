package com.jobalert.server.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

	@Bean
	OpenAPI jobAlertOpenApi() {
		return new OpenAPI().info(new Info()
				.title("Job Alert API")
				.description("Backend for the Government Job Alert Platform")
				.version("v1"));
	}
}
