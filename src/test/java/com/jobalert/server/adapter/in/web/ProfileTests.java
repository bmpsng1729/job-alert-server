package com.jobalert.server.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jobalert.server.adapter.in.web.security.SessionTokens;
import com.jobalert.server.adapter.out.repository.ProfileJpaRepository;
import com.jobalert.server.adapter.out.repository.QualificationJpaRepository;
import com.jobalert.server.adapter.out.repository.UserJpaRepository;
import com.jobalert.server.domain.model.Consent;
import com.jobalert.server.domain.model.ConsentPurpose;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.domain.model.UserStatus;
import com.jobalert.server.service.port.out.ConsentRepository;
import com.jobalert.server.service.port.out.UserRepository;
import jakarta.servlet.http.Cookie;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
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
class ProfileTests {

	private static final String TENTH = """
			{"level":"10TH","status":"COMPLETED"}""";
	private static final String GRADUATE = """
			{"level":"UG","discipline":" Civil Engineering ","institution":"","passingYear":2023,
			 "percentage":71.25,"status":"COMPLETED"}""";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private UserJpaRepository users;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private ConsentRepository consentRepository;

	@Autowired
	private ProfileJpaRepository profiles;

	@Autowired
	private QualificationJpaRepository qualifications;

	@Autowired
	private SessionTokens sessions;

	private Long userId;
	private Cookie session;

	@BeforeEach
	void signInAsAStudentWhoAgreed() {
		users.deleteAll();
		userId = newUser("google-1");
		session = sessionOf(userId);
		consentRepository.save(Consent.grant(userId, ConsentPurpose.PROFILE, "v1"));
	}

	/** Other tests use the same database. Deleting a user also deletes the profile, qualifications and consents. */
	@AfterEach
	void removeTheStudents() {
		users.deleteAll();
	}

	@Test
	void isEmptyAtFirst() throws Exception {
		read(session).andExpect(status().isOk())
				.andExpect(jsonPath("$.dob").value(nullValue()))
				.andExpect(jsonPath("$.pwbd").value(nullValue()))
				.andExpect(jsonPath("$.updatedAt").value(nullValue()))
				.andExpect(jsonPath("$.qualifications.length()").value(0));
	}

	@Test
	void savesManyQualificationsAtOnce() throws Exception {
		String[] levels = {"10TH", "12TH", "ITI", "DIPLOMA", "UG"};
		List<String> rows = new ArrayList<>();
		for (String level : levels) {
			rows.add("{\"level\":\"" + level + "\",\"status\":\"COMPLETED\"}");
		}
		send(profile("2001-02-03", String.join(",", rows))).andExpect(status().isOk());

		ResultActions loaded = read(session).andExpect(jsonPath("$.qualifications.length()").value(5));
		for (int i = 0; i < levels.length; i++) {
			loaded.andExpect(jsonPath("$.qualifications[" + i + "].level").value(levels[i]));
		}
	}

	@Test
	void savesTheProfileAndQualifications() throws Exception {
		ResultActions saved = send(profile("2001-02-03", TENTH + "," + GRADUATE));
		ResultActions loaded = read(session);

		for (ResultActions result : new ResultActions[] {saved, loaded}) {
			result.andExpect(status().isOk())
					.andExpect(jsonPath("$.dob").value("2001-02-03"))
					.andExpect(jsonPath("$.gender").value("FEMALE"))
					.andExpect(jsonPath("$.category").value("OBC_NCL"))
					.andExpect(jsonPath("$.stateCode").value("JH"))
					.andExpect(jsonPath("$.district").value("Ranchi"))
					.andExpect(jsonPath("$.pwbd").value(false))
					.andExpect(jsonPath("$.exServiceman").value(true))
					.andExpect(jsonPath("$.updatedAt").isNotEmpty())
					.andExpect(jsonPath("$.qualifications.length()").value(2))
					.andExpect(jsonPath("$.qualifications[0].level").value("10TH"))
					.andExpect(jsonPath("$.qualifications[0].percentage").value(nullValue()))
					.andExpect(jsonPath("$.qualifications[1].level").value("UG"))
					.andExpect(jsonPath("$.qualifications[1].discipline").value("Civil Engineering"))
					.andExpect(jsonPath("$.qualifications[1].institution").value(nullValue()))
					.andExpect(jsonPath("$.qualifications[1].passingYear").value(2023))
					.andExpect(jsonPath("$.qualifications[1].percentage").value(71.25))
					.andExpect(jsonPath("$.qualifications[1].status").value("COMPLETED"));
		}
	}

	@Test
	void savingAgainReplacesEverything() throws Exception {
		send(profile("2001-02-03", TENTH + "," + GRADUATE)).andExpect(status().isOk());
		send(profile("2000-01-01", GRADUATE)).andExpect(status().isOk());

		read(session).andExpect(jsonPath("$.dob").value("2000-01-01"))
				.andExpect(jsonPath("$.qualifications.length()").value(1))
				.andExpect(jsonPath("$.qualifications[0].level").value("UG"));
		assertThat(profiles.count()).isEqualTo(1);
		assertThat(qualifications.count()).isEqualTo(1);
	}

	@Test
	void savingTheProfileMakesTheAccountActive() throws Exception {
		assertThat(userRepository.findById(userId).orElseThrow().getStatus()).isEqualTo(UserStatus.ONBOARDING);

		send(profile("2001-02-03", TENTH)).andExpect(status().isOk());

		assertThat(userRepository.findById(userId).orElseThrow().getStatus()).isEqualTo(UserStatus.ACTIVE);
	}

	@Test
	void needsProfileConsent() throws Exception {
		Cookie other = sessionOf(newUser("google-2"));

		mvc.perform(put("/me/profile").cookie(other).contentType(MediaType.APPLICATION_JSON)
						.content(profile("2001-02-03", TENTH)))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.error").value("Agree to the use of your profile before saving it."));

		assertThat(profiles.count()).isZero();
	}

	@Test
	void studentsHaveTheirOwnProfiles() throws Exception {
		Long otherId = newUser("google-2");
		Cookie other = sessionOf(otherId);
		consentRepository.save(Consent.grant(otherId, ConsentPurpose.PROFILE, "v1"));
		send(profile("2001-02-03", TENTH)).andExpect(status().isOk());

		read(other).andExpect(jsonPath("$.dob").value(nullValue()));
		mvc.perform(put("/me/profile").cookie(other).contentType(MediaType.APPLICATION_JSON)
				.content(profile("1999-09-09", GRADUATE))).andExpect(status().isOk());

		read(session).andExpect(jsonPath("$.dob").value("2001-02-03"))
				.andExpect(jsonPath("$.qualifications[0].level").value("10TH"));
	}

	@Test
	void studentsMustBeAdults() throws Exception {
		LocalDate turns18Today = LocalDate.now(ZoneId.of("Asia/Kolkata")).minusYears(18);

		refuses(profile("0201-02-03", TENTH), "Check the date of birth.");
		send(profile(turns18Today.toString(), TENTH)).andExpect(status().isOk());

		// A wrong edit of a finished profile changes nothing.
		refuses(profile(turns18Today.plusDays(1).toString(), TENTH), "You must be 18 or older to use this service.");
		read(session).andExpect(jsonPath("$.dob").value(turns18Today.toString()));
	}

	@Test
	void keepsNothingAboutANewStudentUnder18() throws Exception {
		LocalDate tooYoung = LocalDate.now(ZoneId.of("Asia/Kolkata")).minusYears(18).plusDays(1);

		refuses(profile(tooYoung.toString(), TENTH),
				"You must be 18 or older to use this service. Your account has been deleted.");

		assertThat(users.count()).isZero();
		read(session).andExpect(status().isUnauthorized());
	}

	@Test
	void refusesWrongValues() throws Exception {
		String good = profile("2001-02-03", GRADUATE);

		refuses(good.replace("2001-02-03", "2001-02-30"), "dob has an invalid value");
		refuses(good.replace("FEMALE", "female"), "gender must be MALE, FEMALE or TRANSGENDER");
		refuses(good.replace("OBC_NCL", "OBC"), "category must be GEN, EWS, OBC_NCL, OBC_CL, SC or ST");
		refuses(good.replace("JH", "Jharkhand"), "stateCode must be two capital letters, such as JH");
		refuses(good.replace("Ranchi", " "), "district is required");
		refuses(good.replace("\"pwbd\":false,", ""), "pwbd must be true or false");
		refuses(good.replace("\"UG\"", "\"BTECH\""), "level must be 10TH, 12TH, ITI, DIPLOMA, UG, PG or PHD");
		refuses(good.replace("71.25", "100.01"), "percentage must be between 0 and 100");
		refuses(good.replace("71.25", "71.255"), "percentage can have at most 2 decimal places");
		refuses(good.replace("2023", "2099"), "A completed qualification cannot have a passing year in the future.");
		refuses(profile("2001-02-03", ""), "Add at least one qualification");
		refuses(profile("2001-02-03", "null"), "A qualification cannot be null");

		assertThat(profiles.count()).isZero();
	}

	@Test
	void needsALogin() throws Exception {
		mvc.perform(get("/me/profile")).andExpect(status().isUnauthorized());
		mvc.perform(put("/me/profile").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isUnauthorized());
	}

	private Long newUser(String googleSub) {
		return userRepository.save(User.register(googleSub, googleSub + "@example.com", "Sample Student", null)).getId();
	}

	private Cookie sessionOf(Long id) {
		return new Cookie("session", sessions.createCookie(id).getValue());
	}

	private String profile(String dob, String qualificationList) {
		return """
				{"dob":"%s","gender":"FEMALE","category":"OBC_NCL","stateCode":"JH","district":"Ranchi",
				 "pwbd":false,"exServiceman":true,"qualifications":[%s]}
				""".formatted(dob, qualificationList);
	}

	private ResultActions read(Cookie cookie) throws Exception {
		return mvc.perform(get("/me/profile").cookie(cookie));
	}

	private ResultActions send(String json) throws Exception {
		return mvc.perform(put("/me/profile").cookie(session).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private void refuses(String json, String message) throws Exception {
		send(json).andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value(message));
	}
}
