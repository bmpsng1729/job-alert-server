package com.jobalert.server.adapter.in.web;

import com.jobalert.server.adapter.in.web.dto.HealthResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Health")
public class HealthController {

	@GetMapping("/health")
	@Operation(summary = "Check that the server is running")
	public HealthResponse health() {
		return new HealthResponse("UP");
	}
}
