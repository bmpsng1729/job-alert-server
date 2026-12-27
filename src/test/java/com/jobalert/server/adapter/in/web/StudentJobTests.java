package com.jobalert.server.adapter.in.web;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jobalert.server.adapter.in.web.security.SessionTokens;
import com.jobalert.server.adapter.out.repository.JobJpaRepository;
import com.jobalert.server.adapter.out.repository.UserJobJpaRepository;
import com.jobalert.server.adapter.out.repository.UserJpaRepository;
import com.jobalert.server.adapter.out.repository.entity.AgeRelaxationEmbeddable;
import com.jobalert.server.adapter.out.repository.entity.JobFeeEmbeddable;
import com.jobalert.server.adapter.out.repository.entity.JpaJobEntity;
import com.jobalert.server.adapter.out.repository.entity.JpaJobPostEntity;
import com.jobalert.server.adapter.out.repository.entity.JpaPostQualificationEntity;
import com.jobalert.server.adapter.out.repository.entity.JpaUserJobEntity;
import com.jobalert.server.adapter.out.repository.entity.UserJobId;
import com.jobalert.server.domain.model.AgeRelaxationGroup;
import com.jobalert.server.domain.model.AllowedGender;
import com.jobalert.server.domain.model.Category;
import com.jobalert.server.domain.model.Consent;
import com.jobalert.server.domain.model.ConsentPurpose;
import com.jobalert.server.domain.model.FeeCategory;
import com.jobalert.server.domain.model.FeeGender;
import com.jobalert.server.domain.model.Gender;
import com.jobalert.server.domain.model.JobStatus;
import com.jobalert.server.domain.model.Qualification;
import com.jobalert.server.domain.model.QualificationLevel;
import com.jobalert.server.domain.model.QualificationStatus;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.command.UpdateProfileCommand;
import com.jobalert.server.service.port.in.ProfileUseCase;
import com.jobalert.server.service.port.out.ConsentRepository;
import com.jobalert.server.service.port.out.UserRepository;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Uses the same settings as JobAlertServerApplicationTests, so both share one running app. */
@SpringBootTest(properties = "app.client-origin=http://localhost:5173")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StudentJobTests {

	private static final Instant APPLIED_AT = Instant.parse("2026-01-02T03:04:05Z");

	private final LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));

	@Autowired
	private MockMvc mvc;

	@Autowired
	private UserJpaRepository users;

	@Autowired
	private JobJpaRepository jobs;

	@Autowired
	private UserJobJpaRepository userJobs;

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

	private Long adminId;
	private Long userId;
	private Cookie session;

	@BeforeEach
	void signInAsAGraduate() {
		removeEverything();
		jdbc.update("INSERT INTO admins (email, role) VALUES ('admin@example.com', 'OWNER')");
		adminId = jdbc.queryForObject("SELECT id FROM admins", Long.class);
		userId = newUser("google-1");
		session = sessionOf(userId);
		consentRepository.save(Consent.grant(userId, ConsentPurpose.PROFILE, "v1"));
		saveProfile(QualificationLevel.UG);
	}

	/** Other tests use the same database. */
	@AfterEach
	void removeEverything() {
		users.deleteAll();
		jobs.deleteAll();
		jdbc.update("DELETE FROM admins");
	}

	@Test
	void eachJobIsInOneList() throws Exception {
		job("Last day today", today, 100);
		job("No last date", null, 100);
		job("Closed yesterday", today.minusDays(1), 100);
		Long applied = job("Applied", today.plusDays(5), 100);
		Long appliedAndPast = job("Applied and past", today.minusDays(5), 100);
		apply(userId, applied);
		apply(userId, appliedAndPast);

		assertTitles("?view=todo", "Last day today", "No last date");
		assertTitles("?view=missed", "Closed yesterday");
		assertTitles("?view=applied", "Applied and past", "Applied");
		for (String view : List.of("todo", "missed", "applied")) {
			read("?view=" + view).andExpect(jsonPath("$.counts.todo").value(2))
					.andExpect(jsonPath("$.counts.missed").value(1))
					.andExpect(jsonPath("$.counts.applied").value(2));
		}
	}

	@Test
	void showsOnlyTheEligiblePostsAndTheirBestPay() throws Exception {
		job("Exam", JobStatus.PUBLISHED, today,
				post("Clerk", QualificationLevel.TWELFTH, 19900),
				post("Officer", QualificationLevel.UG, 44900),
				post("Professor", QualificationLevel.PHD, 90000));
		job("Doctors only", JobStatus.PUBLISHED, today, post("Professor", QualificationLevel.PHD, 90000));

		read("").andExpect(status().isOk())
				.andExpect(jsonPath("$.totalJobs").value(1))
				.andExpect(jsonPath("$.jobs[0].title").value("Exam"))
				.andExpect(jsonPath("$.jobs[0].organisation").value("Sample Board"))
				.andExpect(jsonPath("$.jobs[0].applyEnd").value(today.toString()))
				.andExpect(jsonPath("$.jobs[0].officialUrl").value("https://example.com"))
				.andExpect(jsonPath("$.jobs[0].appliedAt").value(nullValue()))
				.andExpect(jsonPath("$.jobs[0].startingPay").value(44900))
				.andExpect(jsonPath("$.jobs[0].eligiblePosts[*].postName", contains("Clerk", "Officer")))
				.andExpect(jsonPath("$.jobs[0].eligiblePosts[1].payLevel").value("Level 1"));
	}

	@Test
	void sortsByLastDateOrPay() throws Exception {
		job("Later", today.plusDays(9), 30000);
		job("Sooner", today.plusDays(1), 20000);
		job("Pay not stated", today.plusDays(3), null);
		job("Later, high pay", today.plusDays(8), 50000);
		job("Sooner, high pay", today.plusDays(7), 50000);

		assertTitles("", "Sooner", "Pay not stated", "Sooner, high pay", "Later, high pay", "Later");
		assertTitles("?sort=salary", "Sooner, high pay", "Later, high pay", "Later", "Sooner", "Pay not stated");
	}

	@Test
	void draftsAreHiddenAndClosedJobsAreNotToDo() throws Exception {
		Long draft = job("Draft", JobStatus.DRAFT, today, post("Clerk", QualificationLevel.UG, 1));
		job("Old draft", JobStatus.DRAFT, today.minusDays(1), post("Clerk", QualificationLevel.UG, 1));
		job("Closed early", JobStatus.CLOSED, today, post("Clerk", QualificationLevel.UG, 1));
		job("Closed", JobStatus.CLOSED, today.minusDays(1), post("Clerk", QualificationLevel.UG, 1));
		apply(userId, draft);

		assertEmpty("?view=todo");
		assertTitles("?view=missed", "Closed");
		assertEmpty("?view=applied");
	}

	@Test
	void anAppliedJobStaysAfterTheProfileChanges() throws Exception {
		apply(userId, job("Applied", today, 100));
		saveProfile(QualificationLevel.TENTH);

		read("?view=applied").andExpect(jsonPath("$.jobs[0].title").value("Applied"))
				.andExpect(jsonPath("$.jobs[0].appliedAt").value("2026-01-02T03:04:05Z"))
				.andExpect(jsonPath("$.jobs[0].startingPay").value(nullValue()))
				.andExpect(jsonPath("$.jobs[0].eligiblePosts", empty()));
	}

	@Test
	void hasTwentyJobsOnAPage() throws Exception {
		for (int i = 0; i < 21; i++) {
			job("Job " + i, today, 100);
		}

		read("").andExpect(jsonPath("$.jobs.length()").value(20))
				.andExpect(jsonPath("$.jobs[0].title").value("Job 0"))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(20))
				.andExpect(jsonPath("$.totalJobs").value(21))
				.andExpect(jsonPath("$.totalPages").value(2));
		assertTitles("?page=1", "Job 20");
		read("?page=2").andExpect(status().isOk()).andExpect(jsonPath("$.jobs", empty()))
				.andExpect(jsonPath("$.totalJobs").value(21));
		read("?page=2147483647").andExpect(status().isOk()).andExpect(jsonPath("$.jobs", empty()));
	}

	@Test
	void matchesNothingWithoutAProfileOrItsConsent() throws Exception {
		job("Open", today, 100);
		read(sessionOf(newUser("google-2")), "").andExpect(status().isOk()).andExpect(jsonPath("$.jobs", empty()));

		assertTitles("", "Open");
		for (Consent consent : consentRepository.findActiveByUserId(userId)) {
			consentRepository.save(consent.withdraw());
		}
		assertEmpty("");
	}

	/** The profile form does not ask for a subject, so we do not know if the student is eligible. Marks are not checked. */
	@Test
	void hidesPostsThatNeedASubjectButNotPostsThatNeedMarks() throws Exception {
		Long id = job("Open", today, 100);
		jdbc.update("UPDATE post_qualifications SET discipline = 'Law'");
		assertEmpty("?view=all");
		mvc.perform(get("/me/jobs/" + id).cookie(session)).andExpect(status().isNotFound());

		jdbc.update("UPDATE post_qualifications SET discipline = NULL, min_percentage = 60");
		assertTitles("?view=all", "Open");
		mvc.perform(get("/me/jobs/" + id).cookie(session)).andExpect(status().isOk())
				.andExpect(jsonPath("$.eligiblePosts[0].checks.neededPercentage").value(60.0));

		jdbc.update("UPDATE post_qualifications SET min_percentage = NULL");
		assertTitles("?view=all", "Open");
	}

	@Test
	void studentsHaveTheirOwnLists() throws Exception {
		Long jobId = job("Open", today, 100);
		apply(newUser("google-2"), jobId);

		assertTitles("?view=todo", "Open");
		assertEmpty("?view=applied");
	}

	@Test
	void allListsToDoJobsFirstThenAppliedJobs() throws Exception {
		apply(userId, job("Applied", today, 90000));
		job("Later", today.plusDays(9), 30000);
		job("Sooner", today.plusDays(1), 20000);
		job("Missed", today.minusDays(1), 100);

		assertTitles("?view=all", "Sooner", "Later", "Applied");
		assertTitles("?view=all&sort=salary", "Later", "Sooner", "Applied");
	}

	@Test
	void marksAJobAsAppliedAndUndoesIt() throws Exception {
		Long jobId = job("Open", today, 100);
		String path = "/me/jobs/" + jobId + "/application";

		mvc.perform(put(path).cookie(session)).andExpect(status().isNoContent());
		assertTitles("?view=applied", "Open");
		assertEmpty("?view=todo");

		// Undoing twice is fine.
		mvc.perform(delete(path).cookie(session)).andExpect(status().isNoContent());
		mvc.perform(delete(path).cookie(session)).andExpect(status().isNoContent());
		assertTitles("?view=todo", "Open");
		assertEmpty("?view=applied");
	}

	@Test
	void markingAgainKeepsTheFirstTime() throws Exception {
		Long jobId = job("Open", today, 100);
		apply(userId, jobId);

		mvc.perform(put("/me/jobs/" + jobId + "/application").cookie(session)).andExpect(status().isNoContent());
		read("/" + jobId).andExpect(jsonPath("$.appliedAt").value("2026-01-02T03:04:05Z"));
	}

	@Test
	void marksOnlyJobsTheStudentCanSee() throws Exception {
		Long draft = job("Draft", JobStatus.DRAFT, today, post("Clerk", QualificationLevel.UG, 1));
		Long doctorsOnly = job("Doctors", JobStatus.PUBLISHED, today, post("Professor", QualificationLevel.PHD, 1));

		for (Long jobId : List.of(draft, doctorsOnly, -1L)) {
			mvc.perform(put("/me/jobs/" + jobId + "/application").cookie(session)).andExpect(status().isNotFound());
		}
		mvc.perform(put("/me/jobs/" + draft + "/application")).andExpect(status().isUnauthorized());
		mvc.perform(delete("/me/jobs/" + draft + "/application")).andExpect(status().isUnauthorized());
	}

	@Test
	void undoingLeavesOtherStudentsAlone() throws Exception {
		Long jobId = job("Open", today, 100);
		Long otherId = newUser("google-2");
		apply(otherId, jobId);

		mvc.perform(delete("/me/jobs/" + jobId + "/application").cookie(session)).andExpect(status().isNoContent());
		read(sessionOf(otherId), "?view=applied").andExpect(jsonPath("$.jobs[0].title").value("Open"));
	}

	@Test
	void refusesWrongValues() throws Exception {
		refuses("?view=other", "view must be all, todo, applied or missed");
		refuses("?sort=title", "sort must be last_date or salary");
		refuses("?page=-1", "page must be 0 or more");
		refuses("?page=abc", "page has an invalid value");
	}

	@Test
	void needsALogin() throws Exception {
		mvc.perform(get("/me/jobs")).andExpect(status().isUnauthorized());
	}

	@Test
	void detailsExplainTheMatchAndTheFee() throws Exception {
		Qualification degree = new Qualification(QualificationLevel.UG, "Civil Engineering", null, 2023,
				new BigDecimal("71.25"), QualificationStatus.COMPLETED);
		profileUseCase.update(new UpdateProfileCommand(userId, LocalDate.of(1998, 6, 1), Gender.FEMALE,
				Category.OBC_NCL, "JH", "Ranchi", false, false, List.of(degree)));
		JpaJobPostEntity engineer = new JpaJobPostEntity(null, "Engineer", 5, 21, 27, LocalDate.of(2026, 1, 1),
				AllowedGender.ANY, "JH", 44900, 142400, "Level 7",
				List.of(new JpaPostQualificationEntity(null, QualificationLevel.UG, "Civil Engineering",
						new BigDecimal("60"))),
				Set.of(new AgeRelaxationEmbeddable(AgeRelaxationGroup.OBC_NCL, 3),
						new AgeRelaxationEmbeddable(AgeRelaxationGroup.SC, 5)));
		Long jobId = jobs.save(new JpaJobEntity(null, "Sample Board", "01/2026", "Exam", today.minusDays(5), today,
				today.plusDays(60), "https://example.com", "https://example.com/a.pdf", "Fill the form\r\nPay the fee",
				"Photo\n\n Signature \n", JobStatus.PUBLISHED, null, adminId,
				List.of(engineer, post("Professor", QualificationLevel.PHD, 90000)),
				Set.of(new JobFeeEmbeddable(FeeCategory.ANY, FeeGender.ANY, 100),
						new JobFeeEmbeddable(FeeCategory.ANY, FeeGender.FEMALE, 0)))).getId();

		String checks = "$.eligiblePosts[0].checks.";
		read("/" + jobId).andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Exam"))
				.andExpect(jsonPath("$.examDate").value(today.plusDays(60).toString()))
				.andExpect(jsonPath("$.officialUrl").value("https://example.com"))
				.andExpect(jsonPath("$.notificationPdfUrl").value("https://example.com/a.pdf"))
				.andExpect(jsonPath("$.howToApply", contains("Fill the form", "Pay the fee")))
				.andExpect(jsonPath("$.documentsRequired", contains("Photo", "Signature")))
				.andExpect(jsonPath("$.appliedAt").value(nullValue()))
				.andExpect(jsonPath("$.closed").value(false))
				.andExpect(jsonPath("$.fee").value(0))
				.andExpect(jsonPath("$.eligiblePosts[*].postName", contains("Engineer")))
				.andExpect(jsonPath("$.eligiblePosts[0].salaryMax").value(142400))
				.andExpect(jsonPath(checks + "neededLevel").value("UG"))
				.andExpect(jsonPath(checks + "neededDiscipline").value("Civil Engineering"))
				.andExpect(jsonPath(checks + "neededPercentage").value(60.0))
				.andExpect(jsonPath(checks + "yourPercentage").value(71.25))
				.andExpect(jsonPath(checks + "maxAge").value(27))
				.andExpect(jsonPath(checks + "relaxationGroup").value("OBC_NCL"))
				.andExpect(jsonPath(checks + "extraYears").value(3))
				.andExpect(jsonPath(checks + "yourAge").value(27))
				.andExpect(jsonPath(checks + "genderAllowed").value("ANY"))
				.andExpect(jsonPath(checks + "yourGender").value("FEMALE"))
				.andExpect(jsonPath(checks + "stateCode").value("JH"))
				.andExpect(jsonPath(checks + "yourStateCode").value("JH"));
	}

	@Test
	void detailsLeaveUnknownValuesEmpty() throws Exception {
		Long jobId = job("Exam", JobStatus.PUBLISHED, null, post("Clerk", QualificationLevel.TWELFTH, null));

		read("/" + jobId).andExpect(status().isOk())
				.andExpect(jsonPath("$.closed").value(false))
				.andExpect(jsonPath("$.fee").value(nullValue()))
				.andExpect(jsonPath("$.documentsRequired", empty()))
				.andExpect(jsonPath("$.howToApply", empty()))
				.andExpect(jsonPath("$.eligiblePosts[0].checks.neededLevel").value("12TH"))
				.andExpect(jsonPath("$.eligiblePosts[0].checks.yourLevel").value("UG"))
				.andExpect(jsonPath("$.eligiblePosts[0].checks.yourAge").value(nullValue()))
				.andExpect(jsonPath("$.eligiblePosts[0].checks.extraYears").value(nullValue()));
	}

	@Test
	void detailsSayWhenAJobIsClosed() throws Exception {
		Long past = job("Past", today.minusDays(1), 100);
		Long closedEarly = job("Closed early", JobStatus.CLOSED, today, post("Clerk", QualificationLevel.UG, 1));

		read("/" + past).andExpect(jsonPath("$.closed").value(true));
		read("/" + closedEarly).andExpect(jsonPath("$.closed").value(true));
	}

	@Test
	void detailsAreHiddenUnlessTheJobMatchesOrWasAppliedFor() throws Exception {
		Long draft = job("Draft", JobStatus.DRAFT, today, post("Clerk", QualificationLevel.UG, 1));
		apply(userId, draft);
		Long doctorsOnly = job("Doctors", JobStatus.PUBLISHED, today, post("Professor", QualificationLevel.PHD, 1));
		Long other = job("Open", today, 100);

		isNotFound(session, draft);
		isNotFound(session, doctorsOnly);
		isNotFound(session, -1L);
		isNotFound(sessionOf(newUser("google-2")), other);

		apply(userId, doctorsOnly);
		read("/" + doctorsOnly).andExpect(status().isOk())
				.andExpect(jsonPath("$.appliedAt").value("2026-01-02T03:04:05Z"))
				.andExpect(jsonPath("$.eligiblePosts", empty()));

		for (Consent consent : consentRepository.findActiveByUserId(userId)) {
			consentRepository.save(consent.withdraw());
		}
		isNotFound(session, other);
		read("/" + doctorsOnly).andExpect(status().isOk()).andExpect(jsonPath("$.fee").value(nullValue()));
	}

	@Test
	void detailsNeedALoginAndANumber() throws Exception {
		mvc.perform(get("/me/jobs/1")).andExpect(status().isUnauthorized());
		refuses("/abc", "id has an invalid value");
	}

	private void isNotFound(Cookie cookie, Long jobId) throws Exception {
		read(cookie, "/" + jobId).andExpect(status().isNotFound())
				.andExpect(jsonPath("$.error").value("Job not found"));
	}

	private Long newUser(String googleSub) {
		return userRepository.save(User.register(googleSub, googleSub + "@example.com", "Sample Student", null)).getId();
	}

	private Cookie sessionOf(Long id) {
		return new Cookie("session", sessions.createCookie(id).getValue());
	}

	private void saveProfile(QualificationLevel level) {
		Qualification qualification = new Qualification(level, null, null, null, null, QualificationStatus.COMPLETED);
		profileUseCase.update(new UpdateProfileCommand(userId, LocalDate.of(2001, 2, 3), Gender.FEMALE,
				Category.GEN, "JH", "Ranchi", false, false, List.of(qualification)));
	}

	/** Saves a published job with one post for graduates. */
	private Long job(String title, LocalDate lastDate, Integer pay) {
		return job(title, JobStatus.PUBLISHED, lastDate, post("Officer", QualificationLevel.UG, pay));
	}

	private Long job(String title, JobStatus status, LocalDate lastDate, JpaJobPostEntity... posts) {
		return jobs.save(new JpaJobEntity(null, "Sample Board", title, title, null, lastDate, null,
				"https://example.com", null, null, null, status, null, adminId, List.of(posts), Set.of())).getId();
	}

	private JpaJobPostEntity post(String name, QualificationLevel level, Integer pay) {
		return new JpaJobPostEntity(null, name, 5, null, null, null, AllowedGender.ANY, null, pay, null, "Level 1",
				List.of(new JpaPostQualificationEntity(null, level, null, null)), Set.of());
	}

	private void apply(Long studentId, Long jobId) {
		userJobs.save(new JpaUserJobEntity(new UserJobId(studentId, jobId), APPLIED_AT));
	}

	private ResultActions read(String query) throws Exception {
		return read(session, query);
	}

	private ResultActions read(Cookie cookie, String query) throws Exception {
		return mvc.perform(get("/me/jobs" + query).cookie(cookie));
	}

	private void assertTitles(String query, String... titles) throws Exception {
		read(query).andExpect(status().isOk()).andExpect(jsonPath("$.jobs[*].title", contains(titles)));
	}

	private void assertEmpty(String query) throws Exception {
		read(query).andExpect(status().isOk()).andExpect(jsonPath("$.jobs", empty()))
				.andExpect(jsonPath("$.totalJobs").value(0)).andExpect(jsonPath("$.totalPages").value(0));
	}

	private void refuses(String query, String message) throws Exception {
		read(query).andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value(message));
	}
}
