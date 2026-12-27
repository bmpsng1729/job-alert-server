package com.jobalert.server.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jobalert.server.adapter.in.web.security.SessionTokens;
import com.jobalert.server.adapter.out.repository.JobJpaRepository;
import com.jobalert.server.adapter.out.repository.UserJpaRepository;
import com.jobalert.server.domain.model.Category;
import com.jobalert.server.domain.model.Consent;
import com.jobalert.server.domain.model.ConsentPurpose;
import com.jobalert.server.domain.model.Gender;
import com.jobalert.server.domain.model.Qualification;
import com.jobalert.server.domain.model.QualificationLevel;
import com.jobalert.server.domain.model.QualificationStatus;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.command.UpdateProfileCommand;
import com.jobalert.server.service.port.in.ProfileUseCase;
import com.jobalert.server.service.port.out.ConsentRepository;
import com.jobalert.server.service.port.out.UserRepository;
import jakarta.servlet.http.Cookie;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** ADMIN_EMAILS is admin@example.com in the test settings. */
@SpringBootTest(properties = "app.client-origin=http://localhost:5173")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminTests {

	private static final String JOB = """
			{"organisation": "Sample Board", "advtNo": "01/2026", "title": "Staff recruitment",
			 "applyStart": "2026-01-01", "applyEnd": "2026-01-31", "examDate": null,
			 "officialUrl": "https://example.com", "notificationPdfUrl": null,
			 "documentsRequired": ["Photo", "Signature"], "howToApply": ["Fill the form"], "status": "PUBLISHED",
			 "posts": [
			  {"postName": "Clerk", "vacancies": 45, "minAge": 18, "maxAge": 27, "ageAsOn": "2026-01-01",
			   "genderAllowed": "ANY", "stateCode": "JH", "salaryMin": 19900, "salaryMax": 63200, "payLevel": "Level 2",
			   "qualifications": [{"level": "12TH", "minPercentage": 50.5}, {"level": "ITI", "discipline": "Welder"}],
			   "ageRelaxations": [{"appliesTo": "SC", "extraYears": 5}]},
			  {"postName": "Professor", "genderAllowed": "FEMALE", "qualifications": [{"level": "PHD"}]}],
			 "fees": [{"category": "ANY", "gender": "ANY", "amount": 100}, {"category": "ANY", "gender": "FEMALE", "amount": 0}]}
			""";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private UserJpaRepository users;

	@Autowired
	private JobJpaRepository jobs;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private ConsentRepository consentRepository;

	@Autowired
	private ProfileUseCase profileUseCase;

	@Autowired
	private SessionTokens sessions;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private ApplicationRunner adminSetup;

	private Cookie admin;

	@BeforeEach
	void signInAsAdmin() throws Exception {
		removeEverything();
		adminSetup.run(null);
		admin = sessionOf(newUser("Admin@Example.com"));
	}

	/** Other tests use the same database. */
	@AfterEach
	void removeEverything() {
		users.deleteAll();
		jobs.deleteAll();
		jdbc.update("DELETE FROM audit_logs");
		jdbc.update("DELETE FROM admins");
	}

	@Test
	void onlyEmailsInTheSettingsAreAdmins() throws Exception {
		// A row in the table is not enough.
		jdbc.update("INSERT INTO admins (email, role) VALUES ('other@example.com', 'OWNER')");
		Cookie student = sessionOf(newUser("other@example.com"));

		mvc.perform(get("/admin/jobs")).andExpect(status().isUnauthorized());
		for (String path : List.of("/admin/jobs", "/admin/students", "/admin/anything")) {
			mvc.perform(get(path).cookie(student)).andExpect(status().isForbidden())
					.andExpect(jsonPath("$.error").value("Only admins can do this."));
		}
		mvc.perform(post("/admin/jobs").cookie(student).contentType(MediaType.APPLICATION_JSON).content(JOB))
				.andExpect(status().isForbidden());
		assertThat(jobs.count()).isZero();

		mvc.perform(get("/auth/me").cookie(student)).andExpect(jsonPath("$.user.adminRole").value(nullValue()));
		mvc.perform(get("/auth/me").cookie(admin)).andExpect(jsonPath("$.user.adminRole").value("OWNER"));
	}

	@Test
	void startingAgainDoesNotAddTheAdminTwice() throws Exception {
		adminSetup.run(null);
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM admins", Integer.class)).isEqualTo(1);
	}

	@Test
	void createsAJobWithItsPostsAndRules() throws Exception {
		create(JOB).andExpect(status().isCreated()).andExpect(jsonPath("$.id").isNumber());

		read("/admin/jobs").andExpect(status().isOk())
				.andExpect(jsonPath("$.totalJobs").value(1))
				.andExpect(jsonPath("$.totalPages").value(1))
				.andExpect(jsonPath("$.jobs[0].status").value("PUBLISHED"))
				.andExpect(jsonPath("$.jobs[0].applyEnd").value("2026-01-31"))
				.andExpect(jsonPath("$.jobs[0].documentsRequired", contains("Photo", "Signature")))
				.andExpect(jsonPath("$.jobs[0].fees[*].amount", containsInAnyOrder(100, 0)))
				.andExpect(jsonPath("$.jobs[0].posts[*].postName", contains("Clerk", "Professor")))
				.andExpect(jsonPath("$.jobs[0].posts[0].id").isNumber())
				.andExpect(jsonPath("$.jobs[0].posts[0].stateCode").value("JH"))
				.andExpect(jsonPath("$.jobs[0].posts[0].qualifications[*].level", contains("12TH", "ITI")))
				.andExpect(jsonPath("$.jobs[0].posts[0].qualifications[0].minPercentage").value(50.5))
				.andExpect(jsonPath("$.jobs[0].posts[0].ageRelaxations[0].extraYears").value(5))
				.andExpect(jsonPath("$.jobs[0].posts[1].maxAge").value(nullValue()));
		assertThat(auditActions()).containsExactly("CREATE_JOB");
	}

	@Test
	void refusesTheSameJobTwice() throws Exception {
		create(JOB).andExpect(status().isCreated());
		create(JOB).andExpect(status().isConflict());
		create(JOB.replace("Sample Board", "SAMPLE BOARD")).andExpect(status().isConflict());
		assertThat(jobs.count()).isEqualTo(1);
	}

	@Test
	void refusesJobsThatBreakARule() throws Exception {
		refuses(JOB.replace("\"2026-01-31\"", "\"2025-12-31\""),
				"The last date to apply cannot be before the first date.");
		refuses(JOB.replace("\"maxAge\": 27", "\"maxAge\": 17"),
				"Clerk: the maximum age cannot be below the minimum age.");
		refuses(JOB.replace("\"ageAsOn\": \"2026-01-01\"", "\"ageAsOn\": null"),
				"Clerk: enter the date on which the age is counted.");
		refuses(JOB.replace("63200", "100"), "Clerk: the maximum pay cannot be below the minimum pay.");
		refuses(JOB.replace("\"gender\": \"FEMALE\"", "\"gender\": \"ANY\""),
				"Add only one fee for each category and gender.");
		refuses(JOB.replace("{\"appliesTo\": \"SC\", \"extraYears\": 5}",
				"{\"appliesTo\": \"SC\", \"extraYears\": 5}, {\"appliesTo\": \"SC\", \"extraYears\": 3}"),
				"Clerk: add only one age relaxation for SC.");
		refuses(JOB.replace("https://example.com", "javascript:alert(1)"),
				"officialUrl must start with http:// or https://");
		refuses(JOB.replace("[{\"level\": \"PHD\"}]", "[]"), "Add at least one qualification to each post");
		refuses(JOB.replace("PUBLISHED", "CLOSED"), "A new job must be a draft or published.");
		refuses(JOB.replace("PUBLISHED", "OPEN"), "status must be DRAFT, PUBLISHED or CLOSED");
		refuses(JOB.replace("\"Sample Board\"", "\" \""), "organisation is required");
		assertThat(jobs.count()).isZero();
		assertThat(auditActions()).isEmpty();
	}

	@Test
	void replacesASavedJob() throws Exception {
		Long id = createAndGetId(JOB);
		String changed = """
				{"organisation": "Sample Board", "advtNo": "01/2026", "title": "New title", "applyEnd": "2026-02-28",
				 "officialUrl": "https://example.com/new", "status": "CLOSED",
				 "posts": [{"postName": "Driver", "minAge": 21, "ageAsOn": "2026-01-01", "genderAllowed": "ANY",
				  "qualifications": [{"level": "10TH"}], "ageRelaxations": [{"appliesTo": "ST", "extraYears": 4}]}],
				 "fees": [{"category": "ANY", "gender": "ANY", "amount": 50}]}
				""";
		update(id, changed).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));

		read("/admin/jobs/" + id).andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("New title"))
				.andExpect(jsonPath("$.status").value("CLOSED"))
				.andExpect(jsonPath("$.applyStart").value(nullValue()))
				.andExpect(jsonPath("$.applyEnd").value("2026-02-28"))
				.andExpect(jsonPath("$.documentsRequired", empty()))
				.andExpect(jsonPath("$.fees[*].amount", contains(50)))
				.andExpect(jsonPath("$.posts[*].postName", contains("Driver")))
				.andExpect(jsonPath("$.posts[0].minAge").value(21))
				.andExpect(jsonPath("$.posts[0].qualifications[*].level", contains("10TH")))
				.andExpect(jsonPath("$.posts[0].ageRelaxations[*].appliesTo", contains("ST")));
		assertThat(count("jobs")).isEqualTo(1);
		assertThat(count("job_posts")).isEqualTo(1);
		assertThat(count("post_qualifications")).isEqualTo(1);
		assertThat(auditActions()).containsExactly("CREATE_JOB", "UPDATE_JOB");
	}

	@Test
	void refusesWrongEdits() throws Exception {
		Long id = createAndGetId(JOB);
		create(JOB.replace("01/2026", "02/2026")).andExpect(status().isCreated());

		update(id, JOB.replace("01/2026", "02/2026")).andExpect(status().isConflict());
		update(id, JOB.replace("PUBLISHED", "DRAFT")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("A published job cannot become a draft again. Close it instead."));
		update(id, JOB.replace("\"maxAge\": 27", "\"maxAge\": 17")).andExpect(status().isBadRequest());
		update(id + 1000, JOB.replace("01/2026", "03/2026")).andExpect(status().isNotFound());
		read("/admin/jobs/" + (id + 1000)).andExpect(status().isNotFound());

		read("/admin/jobs/" + id).andExpect(jsonPath("$.posts[0].maxAge").value(27));
		assertThat(auditActions()).containsExactly("CREATE_JOB", "CREATE_JOB");
	}

	@Test
	void publishesADraftByEditingIt() throws Exception {
		Long id = createAndGetId(JOB.replace("PUBLISHED", "DRAFT"));
		update(id, JOB).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PUBLISHED"));
	}

	@Test
	void deletesAJobWithItsPosts() throws Exception {
		Long id = createAndGetId(JOB);
		mvc.perform(delete("/admin/jobs/" + id).cookie(admin)).andExpect(status().isNoContent());
		mvc.perform(delete("/admin/jobs/" + id).cookie(admin)).andExpect(status().isNotFound());

		for (String table : List.of("jobs", "job_posts", "post_qualifications", "post_age_relaxations", "job_fees")) {
			assertThat(count(table)).as(table).isZero();
		}
		assertThat(auditActions()).containsExactly("CREATE_JOB", "DELETE_JOB");
	}

	@Test
	void keepsAJobThatAStudentAppliedFor() throws Exception {
		Long id = createAndGetId(JOB);
		Long studentId = newUser("student@example.com");
		jdbc.update("INSERT INTO user_jobs (user_id, job_id, applied_at) VALUES (?, ?, CURRENT_TIMESTAMP)", studentId, id);

		mvc.perform(delete("/admin/jobs/" + id).cookie(admin)).andExpect(status().isConflict());
		// Editing must not remove the application.
		update(id, JOB.replace("PUBLISHED", "CLOSED")).andExpect(status().isOk());

		assertThat(count("job_posts")).isEqualTo(2);
		assertThat(count("user_jobs")).isEqualTo(1);
		assertThat(auditActions()).containsExactly("CREATE_JOB", "UPDATE_JOB");
	}

	@Test
	void studentsCannotEditOrDeleteJobs() throws Exception {
		Long id = createAndGetId(JOB);
		Cookie student = sessionOf(newUser("student@example.com"));
		mvc.perform(get("/admin/jobs/" + id).cookie(student)).andExpect(status().isForbidden());
		mvc.perform(put("/admin/jobs/" + id).cookie(student).contentType(MediaType.APPLICATION_JSON).content(JOB))
				.andExpect(status().isForbidden());
		mvc.perform(delete("/admin/jobs/" + id).cookie(student)).andExpect(status().isForbidden());
		assertThat(jobs.count()).isEqualTo(1);
	}

	@Test
	void filtersJobsByStatusAndLevel() throws Exception {
		create(JOB).andExpect(status().isCreated());
		create(JOB.replace("01/2026", "02/2026").replace("PUBLISHED", "DRAFT")).andExpect(status().isCreated());

		read("/admin/jobs").andExpect(jsonPath("$.jobs[*].advtNo", contains("02/2026", "01/2026")));
		read("/admin/jobs?status=DRAFT").andExpect(jsonPath("$.jobs[*].advtNo", contains("02/2026")));
		read("/admin/jobs?status=CLOSED").andExpect(jsonPath("$.jobs", empty()));
		// A graduate can apply for the 12th pass post, but not for the PhD post.
		read("/admin/jobs?level=UG&status=PUBLISHED").andExpect(jsonPath("$.totalJobs").value(1))
				.andExpect(jsonPath("$.jobs[0].posts[*].postName", contains("Clerk")));
		read("/admin/jobs?level=PHD").andExpect(jsonPath("$.jobs[0].posts.length()").value(2));
		read("/admin/jobs?level=DIPLOMA").andExpect(jsonPath("$.jobs", empty()));
		read("/admin/jobs?level=&status=").andExpect(jsonPath("$.totalJobs").value(2));
	}

	@Test
	void listsStudentsByHighestCompletedQualification() throws Exception {
		student("graduate@example.com", "JH", Category.SC, Gender.FEMALE,
				completed(QualificationLevel.TENTH), completed(QualificationLevel.UG));
		student("trade@example.com", "BR", Category.GEN, Gender.MALE,
				completed(QualificationLevel.TWELFTH), completed(QualificationLevel.ITI));
		student("studying@example.com", "JH", Category.GEN, Gender.MALE,
				completed(QualificationLevel.TWELFTH), pursuing(QualificationLevel.UG));

		assertStudents("", "studying@example.com", "trade@example.com", "graduate@example.com");
		assertStudents("?level=UG", "graduate@example.com");
		assertStudents("?level=12TH", "studying@example.com", "trade@example.com");
		assertStudents("?level=ITI", "trade@example.com");
		assertStudents("?level=PHD");
		assertStudents("?level=10TH");
		assertStudents("?stateCode=JH&gender=MALE", "studying@example.com");
		assertStudents("?category=SC", "graduate@example.com");
		assertStudents("?level=&stateCode=&category=&gender=", "studying@example.com", "trade@example.com",
				"graduate@example.com");

		read("/admin/students?level=UG")
				.andExpect(jsonPath("$.students[0].highestQualifications[*].level", contains("UG")))
				.andExpect(jsonPath("$.students[0].status").value("ACTIVE"))
				.andExpect(jsonPath("$.students[0].district").value("Ranchi"))
				.andExpect(jsonPath("$.students[0].dob").doesNotExist());
	}

	@Test
	void leavesOutStudentsWithoutConsentAndRecordsEveryView() throws Exception {
		Long id = student("graduate@example.com", "JH", Category.SC, Gender.FEMALE, completed(QualificationLevel.UG));
		assertStudents("", "graduate@example.com");
		for (Consent consent : consentRepository.findActiveByUserId(id)) {
			consentRepository.save(consent.withdraw());
		}
		assertStudents("");
		assertThat(auditActions()).containsExactly("VIEW_STUDENTS", "VIEW_STUDENTS");
	}

	@Test
	void hasTwentyStudentsOnAPage() throws Exception {
		for (int i = 0; i < 21; i++) {
			student("s" + i + "@example.com", "JH", Category.GEN, Gender.MALE, completed(QualificationLevel.UG));
		}
		read("/admin/students").andExpect(jsonPath("$.students.length()").value(20))
				.andExpect(jsonPath("$.totalStudents").value(21)).andExpect(jsonPath("$.totalPages").value(2));
		assertStudents("?page=1", "s0@example.com");
		assertStudents("?page=2");
	}

	@Test
	void refusesWrongFilters() throws Exception {
		for (String path : List.of("/admin/jobs", "/admin/students")) {
			isBadRequest(path + "?level=MBA", "level must be 10TH, 12TH, ITI, DIPLOMA, UG, PG or PHD");
			isBadRequest(path + "?page=-1", "page must be between 0 and 100000");
			isBadRequest(path + "?page=2147483647", "page must be between 0 and 100000");
		}
		isBadRequest("/admin/jobs?status=OPEN", "status has an invalid value");
		isBadRequest("/admin/students?gender=X", "gender has an invalid value");
	}

	private Long newUser(String email) {
		return userRepository.save(User.register(email, email, "Sample Person", null)).getId();
	}

	private Cookie sessionOf(Long id) {
		return new Cookie("session", sessions.createCookie(id).getValue());
	}

	private Long student(String email, String stateCode, Category category, Gender gender,
			Qualification... qualifications) {
		Long id = newUser(email);
		consentRepository.save(Consent.grant(id, ConsentPurpose.PROFILE, "v1"));
		profileUseCase.update(new UpdateProfileCommand(id, LocalDate.of(2001, 2, 3), gender, category, stateCode,
				"Ranchi", false, false, List.of(qualifications)));
		return id;
	}

	private Qualification completed(QualificationLevel level) {
		return new Qualification(level, null, null, null, null, QualificationStatus.COMPLETED);
	}

	private Qualification pursuing(QualificationLevel level) {
		return new Qualification(level, null, null, null, null, QualificationStatus.PURSUING);
	}

	private List<String> auditActions() {
		return jdbc.queryForList("SELECT action FROM audit_logs ORDER BY id", String.class);
	}

	private ResultActions create(String json) throws Exception {
		return mvc.perform(post("/admin/jobs").cookie(admin).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private Long createAndGetId(String json) throws Exception {
		create(json).andExpect(status().isCreated());
		return jdbc.queryForObject("SELECT MAX(id) FROM jobs", Long.class);
	}

	private ResultActions update(Long id, String json) throws Exception {
		return mvc.perform(put("/admin/jobs/" + id).cookie(admin).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private int count(String table) {
		return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
	}

	private void refuses(String json, String message) throws Exception {
		create(json).andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value(message));
	}

	private ResultActions read(String path) throws Exception {
		return mvc.perform(get(path).cookie(admin));
	}

	private void isBadRequest(String path, String message) throws Exception {
		read(path).andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value(message));
	}

	private void assertStudents(String query, String... emails) throws Exception {
		ResultActions result = read("/admin/students" + query).andExpect(status().isOk());
		if (emails.length == 0) {
			result.andExpect(jsonPath("$.students", empty()));
		} else {
			result.andExpect(jsonPath("$.students[*].email", contains(emails)));
		}
	}
}
