package com.jobalert.server;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "app.client-origin=http://localhost:5173")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class JobAlertServerApplicationTests {

	@Autowired
	private MockMvc mvc;

	@Test
	void healthIsUpAndAllowsTheReactApp() throws Exception {
		mvc.perform(get("/health").header("Origin", "http://localhost:5173"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"))
				.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
				.andExpect(header().string("Access-Control-Allow-Credentials", "true"));
	}

	@Test
	void otherOriginsAreRefused() throws Exception {
		mvc.perform(get("/health").header("Origin", "https://other.example"))
				.andExpect(status().isForbidden());
	}

	@Test
	void apiDocsListTheHealthRoute() throws Exception {
		mvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.info.title").value("Job Alert API"))
				.andExpect(jsonPath("$.paths['/health']").exists());
	}
}
