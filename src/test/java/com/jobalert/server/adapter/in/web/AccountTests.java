package com.jobalert.server.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jobalert.server.adapter.in.web.security.SessionTokens;
import com.jobalert.server.adapter.out.repository.UserJpaRepository;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.domain.model.UserStatus;
import com.jobalert.server.service.port.out.UserRepository;
import jakarta.servlet.http.Cookie;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** A student reads, withdraws and deletes their own data. */
@SpringBootTest(properties = "app.client-origin=http://localhost:5173")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccountTests {

	private static final List<String> STUDENT_TABLES = List.of("user_profiles", "user_qualifications", "consents",
			"user_jobs");

	@Autowired
	private MockMvc mvc;

	@Autowired
	private UserJpaRepository users;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private SessionTokens sessions;

	@Autowired
	private JdbcTemplate jdbc;

	private Long userId;
	private Cookie session;
	private Long otherId;
	private Cookie otherSession;

	@BeforeEach
	void addTwoStudentsWhoApplied() throws Exception {
		removeEverything();
		jdbc.update("INSERT INTO admins (email, role) VALUES ('admin@example.com', 'OWNER')");
		jdbc.update("""
				INSERT INTO jobs (organisation, advt_no, title, official_url, status, created_by)
				SELECT 'Sample Board', '01/2026', 'Staff', 'https://example.com', 'PUBLISHED', id FROM admins
				""");
		userId = newUser("google-1");
		session = sessionOf(userId);
		otherId = newUser("google-2");
		otherSession = sessionOf(otherId);
		fillIn(userId, session);
		fillIn(otherId, otherSession);
	}

	/** Other tests use the same database. */
	@AfterEach
	void removeEverything() {
		users.deleteAll();
		jdbc.update("DELETE FROM jobs");
		jdbc.update("DELETE FROM admins");
	}

	@Test
	void showsEverythingStoredAboutTheStudent() throws Exception {
		mvc.perform(get("/me/data").cookie(session)).andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("google-1@example.com"))
				.andExpect(jsonPath("$.googleAccountId").value("google-1"))
				.andExpect(jsonPath("$.profile.dob").value("2001-02-03"))
				.andExpect(jsonPath("$.profile.qualifications[0].level").value("UG"))
				.andExpect(jsonPath("$.consents.length()").value(1))
				.andExpect(jsonPath("$.consents[0].noticeVersion").value("v2"))
				.andExpect(jsonPath("$.consents[0].withdrawnAt").value(nullValue()))
				.andExpect(jsonPath("$.appliedJobs.length()").value(1))
				.andExpect(jsonPath("$.appliedJobs[0].title").value("Staff"));
	}

	@Test
	void deletingTheAccountRemovesAllItsRowsAndNobodyElses() throws Exception {
		mvc.perform(delete("/me").cookie(session)).andExpect(status().isNoContent())
				.andExpect(cookie().maxAge("session", 0));

		assertThat(users.existsById(userId)).isFalse();
		for (String table : STUDENT_TABLES) {
			assertThat(rows(table, userId)).as(table).isZero();
			assertThat(rows(table, otherId)).as(table).isEqualTo(1);
		}
		mvc.perform(get("/auth/me").cookie(session)).andExpect(status().isUnauthorized());
		mvc.perform(get("/auth/me").cookie(otherSession)).andExpect(status().isOk());
	}

	@Test
	void withdrawingConsentDeletesTheProfileButKeepsTheAccount() throws Exception {
		consent(session, false);

		assertThat(rows("user_profiles", userId)).isZero();
		assertThat(rows("user_qualifications", userId)).isZero();
		assertThat(rows("user_jobs", userId)).isZero();
		assertThat(rows("user_profiles", otherId)).isEqualTo(1);
		assertThat(rows("user_jobs", otherId)).isEqualTo(1);
		assertThat(userRepository.findById(userId).orElseThrow().getStatus()).isEqualTo(UserStatus.ONBOARDING);
		// The consent row stays, with the time it was withdrawn.
		mvc.perform(get("/me/data").cookie(session)).andExpect(jsonPath("$.profile").value(nullValue()))
				.andExpect(jsonPath("$.consents[0].withdrawnAt").isNotEmpty());

		// Agreeing again works like the first time.
		consent(session, true);
		saveProfile(session);
		assertThat(userRepository.findById(userId).orElseThrow().getStatus()).isEqualTo(UserStatus.ACTIVE);
	}

	@Test
	void needsALogin() throws Exception {
		mvc.perform(get("/me/data")).andExpect(status().isUnauthorized());
		mvc.perform(delete("/me")).andExpect(status().isUnauthorized());
		assertThat(users.count()).isEqualTo(2);
	}

	private void fillIn(Long id, Cookie cookie) throws Exception {
		consent(cookie, true);
		saveProfile(cookie);
		jdbc.update("INSERT INTO user_jobs (user_id, job_id, applied_at) SELECT ?, id, CURRENT_TIMESTAMP FROM jobs", id);
	}

	private void consent(Cookie cookie, boolean agreed) throws Exception {
		mvc.perform(put("/me/consents").cookie(cookie).contentType(MediaType.APPLICATION_JSON)
				.content("{\"noticeVersion\":\"v2\",\"profile\":" + agreed
						+ ",\"emailAlerts\":false,\"whatsappAlerts\":false}"))
				.andExpect(status().isOk());
	}

	private void saveProfile(Cookie cookie) throws Exception {
		mvc.perform(put("/me/profile").cookie(cookie).contentType(MediaType.APPLICATION_JSON).content("""
				{"dob":"2001-02-03","gender":"FEMALE","category":"SC","stateCode":"JH","district":"Ranchi",
				 "pwbd":false,"exServiceman":false,"qualifications":[{"level":"UG","status":"COMPLETED"}]}
				""")).andExpect(status().isOk());
	}

	private int rows(String table, Long id) {
		return jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE user_id = ?", Integer.class, id);
	}

	private Long newUser(String googleSub) {
		return userRepository.save(User.register(googleSub, googleSub + "@example.com", "Sample Student", null)).getId();
	}

	private Cookie sessionOf(Long id) {
		return new Cookie("session", sessions.createCookie(id).getValue());
	}
}
