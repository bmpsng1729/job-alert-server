package com.jobalert.server.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jobalert.server.adapter.in.web.security.SessionTokens;
import com.jobalert.server.adapter.out.repository.ConsentJpaRepository;
import com.jobalert.server.adapter.out.repository.UserJpaRepository;
import com.jobalert.server.adapter.out.repository.entity.JpaConsentEntity;
import com.jobalert.server.domain.model.ConsentPurpose;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.port.out.UserRepository;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Uses the same settings as JobAlertServerApplicationTests, so both share one running app. */
@SpringBootTest(properties = "app.client-origin=http://localhost:5173")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ConsentTests {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private UserJpaRepository users;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private ConsentJpaRepository consents;

	@Autowired
	private SessionTokens sessions;

	private Long userId;
	private Cookie session;

	@BeforeEach
	void signInAsANewStudent() {
		users.deleteAll();
		userId = newUser("google-1");
		session = sessionOf(userId);
	}

	@Test
	void nothingIsGrantedAtFirst() throws Exception {
		read(session).andExpect(status().isOk())
				.andExpect(jsonPath("$.profile.granted").value(false))
				.andExpect(jsonPath("$.profile.noticeVersion").value(nullValue()))
				.andExpect(jsonPath("$.profile.grantedAt").value(nullValue()))
				.andExpect(jsonPath("$.emailAlerts.granted").value(false))
				.andExpect(jsonPath("$.whatsappAlerts.granted").value(false));
	}

	@Test
	void savesEachChoiceSeparately() throws Exception {
		for (ResultActions result : new ResultActions[] {update("v1", true, false, true), read(session)}) {
			result.andExpect(status().isOk())
					.andExpect(jsonPath("$.profile.granted").value(true))
					.andExpect(jsonPath("$.profile.noticeVersion").value("v1"))
					.andExpect(jsonPath("$.profile.grantedAt").isNotEmpty())
					.andExpect(jsonPath("$.emailAlerts.granted").value(false))
					.andExpect(jsonPath("$.whatsappAlerts.granted").value(true));
		}
	}

	@Test
	void sendingTheSameChoicesAgainChangesNothing() throws Exception {
		update("v1", true, true, false);
		update("v1", true, true, false).andExpect(status().isOk());

		assertThat(consents.findAll()).hasSize(2).allMatch(consent -> consent.getWithdrawnAt() == null);
	}

	@Test
	void withdrawingAndAgreeingAgainKeepsTheHistory() throws Exception {
		update("v1", true, true, false);
		update("v1", true, false, false).andExpect(jsonPath("$.emailAlerts.granted").value(false))
				.andExpect(jsonPath("$.profile.granted").value(true));
		update("v1", true, true, false).andExpect(jsonPath("$.emailAlerts.granted").value(true));

		assertThat(consents.findAll()).filteredOn(consent -> consent.getPurpose() == ConsentPurpose.EMAIL_ALERTS)
				.extracting(consent -> consent.getWithdrawnAt() == null)
				.containsExactlyInAnyOrder(false, true);
	}

	@Test
	void agreeingToANewNoticeIsANewConsent() throws Exception {
		update("v1", true, false, false);
		update("v2", true, false, false).andExpect(jsonPath("$.profile.noticeVersion").value("v2"));

		assertThat(consents.findAll()).hasSize(2)
				.filteredOn(consent -> consent.getWithdrawnAt() != null)
				.singleElement().extracting(JpaConsentEntity::getNoticeVersion).isEqualTo("v1");
	}

	@Test
	void withdrawingClosesDuplicateRowsToo() throws Exception {
		for (int i = 0; i < 2; i++) {
			consents.save(new JpaConsentEntity(null, userId, ConsentPurpose.EMAIL_ALERTS, "v1", Instant.now(), null));
		}
		read(session).andExpect(jsonPath("$.emailAlerts.granted").value(true));

		update("v1", false, false, false).andExpect(jsonPath("$.emailAlerts.granted").value(false));

		assertThat(consents.findAll()).hasSize(2).allMatch(consent -> consent.getWithdrawnAt() != null);
	}

	@Test
	void studentsHaveTheirOwnConsents() throws Exception {
		Cookie other = sessionOf(newUser("google-2"));
		update("v1", true, true, true);

		read(other).andExpect(jsonPath("$.profile.granted").value(false));
	}

	@Test
	void refusesIncompleteRequests() throws Exception {
		send("{\"noticeVersion\":\"v1\",\"profile\":true,\"emailAlerts\":true}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("whatsappAlerts must be true or false"));
		update("", true, true, true).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("noticeVersion is required"));
		update("v".repeat(21), true, true, true).andExpect(status().isBadRequest());

		assertThat(consents.count()).isZero();
	}

	@Test
	void needsALogin() throws Exception {
		mvc.perform(get("/me/consents")).andExpect(status().isUnauthorized());
		mvc.perform(put("/me/consents").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isUnauthorized());
	}

	private Long newUser(String googleSub) {
		return userRepository.save(User.register(googleSub, googleSub + "@example.com", "Sample Student", null)).getId();
	}

	private Cookie sessionOf(Long id) {
		return new Cookie("session", sessions.createCookie(id).getValue());
	}

	private ResultActions read(Cookie cookie) throws Exception {
		return mvc.perform(get("/me/consents").cookie(cookie));
	}

	private ResultActions update(String noticeVersion, boolean profile, boolean email, boolean whatsapp)
			throws Exception {
		return send("""
				{"noticeVersion":"%s","profile":%s,"emailAlerts":%s,"whatsappAlerts":%s}
				""".formatted(noticeVersion, profile, email, whatsapp));
	}

	private ResultActions send(String json) throws Exception {
		return mvc.perform(put("/me/consents").cookie(session).contentType(MediaType.APPLICATION_JSON).content(json));
	}
}
