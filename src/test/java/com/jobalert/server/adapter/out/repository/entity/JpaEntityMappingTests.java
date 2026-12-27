package com.jobalert.server.adapter.out.repository.entity;

import static org.assertj.core.api.Assertions.assertThat;

import com.jobalert.server.domain.model.AdminRole;
import com.jobalert.server.domain.model.AgeRelaxationGroup;
import com.jobalert.server.domain.model.AllowedGender;
import com.jobalert.server.domain.model.CampaignStatus;
import com.jobalert.server.domain.model.Category;
import com.jobalert.server.domain.model.Channel;
import com.jobalert.server.domain.model.ConsentPurpose;
import com.jobalert.server.domain.model.FeeCategory;
import com.jobalert.server.domain.model.FeeGender;
import com.jobalert.server.domain.model.Gender;
import com.jobalert.server.domain.model.JobStatus;
import com.jobalert.server.domain.model.NotificationStatus;
import com.jobalert.server.domain.model.QualificationLevel;
import com.jobalert.server.domain.model.QualificationStatus;
import com.jobalert.server.domain.model.SourceDocumentStatus;
import com.jobalert.server.domain.model.TemplateApprovalStatus;
import com.jobalert.server.domain.model.TemplateCategory;
import com.jobalert.server.domain.model.UserStatus;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * Saves and reloads every entity. Each test is rolled back.
 * Uses the same settings as JobAlertServerApplicationTests, so both share one running app.
 */
@SpringBootTest(properties = "app.client-origin=http://localhost:5173")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class JpaEntityMappingTests {

	private static final Instant TIME = Instant.parse("2026-01-02T03:04:05.123456Z");
	private static final Instant LATER = Instant.parse("2026-02-03T04:05:06Z");
	private static final String JSON = "{\"levels\": [\"UG\"], \"state\": \"BR\"}";
	/** Longer than a VARCHAR(255), to prove that TEXT columns hold it. */
	private static final String LONG_TEXT = "Bring the original certificate. ".repeat(100);

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private JdbcTemplate jdbc;

	@Value("${spring.jpa.hibernate.ddl-auto}")
	private String ddlAuto;

	@Test
	void theAppStartsWithEveryMappingCheckedAgainstTheTables() {
		assertThat(ddlAuto).isEqualTo("validate");
		assertThat(entityManager.getMetamodel().getEntities()).hasSize(14);
	}

	@Test
	void userProfile() {
		Long userId = saveUser();

		assertReloads(new JpaUserProfileEntity(userId, LocalDate.of(2001, 2, 3), Gender.TRANSGENDER, Category.OBC_NCL,
				"BR", "Patna", true, false, TIME), userId);
		assertReloads(new JpaUserProfileEntity(saveUser(), LocalDate.of(2001, 2, 3), Gender.FEMALE, Category.GEN,
				"BR", "Patna", false, true, TIME), null);
	}

	@Test
	void userQualification() {
		Long userId = saveUser();

		assertReloads(new JpaUserQualificationEntity(null, userId, QualificationLevel.UG, "Civil Engineering",
				"Patna University", 2023, new BigDecimal("71.25"), QualificationStatus.COMPLETED), null);
		assertReloads(new JpaUserQualificationEntity(null, userId, QualificationLevel.PG, null, null, null, null,
				QualificationStatus.PURSUING), null);
	}

	@Test
	void consent() {
		assertReloads(new JpaConsentEntity(null, saveUser(), ConsentPurpose.WHATSAPP_ALERTS, "v1", TIME, LATER), null);
	}

	@Test
	void admin() {
		assertReloads(new JpaAdminEntity(null, "owner@example.com", AdminRole.OWNER), null);
	}

	@Test
	void sourceDocument() {
		JpaSourceDocumentEntity saved = new JpaSourceDocumentEntity(null, "https://example.gov.in/a.pdf", "hash-1",
				JSON, SourceDocumentStatus.EXTRACTED, TIME);
		JpaSourceDocumentEntity loaded = saveAndReload(saved, null);

		assertThat(loaded).usingRecursiveComparison().ignoringFields("extracted").isEqualTo(saved);
		assertSameJson(loaded.getExtracted());
		assertStoredAsJsonObject("source_documents", "extracted");
	}

	@Test
	void jobWithAllItsDetails() {
		JpaSourceDocumentEntity document = save(new JpaSourceDocumentEntity(null, "https://example.gov.in/a.pdf",
				"hash-1", null, SourceDocumentStatus.APPROVED, TIME));
		JpaJobEntity saved = job(document.getId());
		JpaJobEntity loaded = saveAndReload(saved, null);

		assertThat(loaded).usingRecursiveComparison().ignoringFields("posts", "fees").isEqualTo(saved);
		assertThat(loaded.getFees()).containsExactlyInAnyOrder(
				new JobFeeEmbeddable(FeeCategory.ANY, FeeGender.FEMALE, 0),
				new JobFeeEmbeddable(FeeCategory.GEN, FeeGender.MALE, 100));

		assertThat(loaded.getPosts()).hasSize(2).allSatisfy(post -> assertThat(post.getJob()).isSameAs(loaded));
		for (int i = 0; i < 2; i++) {
			JpaJobPostEntity savedPost = saved.getPosts().get(i);
			JpaJobPostEntity post = loaded.getPosts().get(i);
			assertThat(post).usingRecursiveComparison().ignoringFields("job", "qualifications", "ageRelaxations")
					.isEqualTo(savedPost);
			assertThat(post.getAgeRelaxations()).isEqualTo(savedPost.getAgeRelaxations());
			assertThat(post.getQualifications()).hasSameSizeAs(savedPost.getQualifications())
					.allSatisfy(qualification -> assertThat(qualification.getPost()).isSameAs(post))
					.usingRecursiveFieldByFieldElementComparatorIgnoringFields("post")
					.containsExactlyElementsOf(savedPost.getQualifications());
		}
		assertThat(loaded.getPosts().get(0).getQualifications()).hasSize(2);
		assertThat(loaded.getPosts().get(0).getAgeRelaxations()).hasSize(2);
	}

	@Test
	void deletingAJobDeletesAllItsDetails() {
		JpaJobEntity job = saveAndReload(job(null), null);
		assertDetailRows(2, 3, 3, 2);

		entityManager.remove(job);
		entityManager.flush();

		assertThat(rows("jobs")).isZero();
		assertDetailRows(0, 0, 0, 0);
	}

	@Test
	void removingAPostOrAQualificationDeletesItsRows() {
		JpaJobEntity job = saveAndReload(job(null), null);

		job.removePost(job.getPosts().get(1));
		JpaJobPostEntity post = job.getPosts().get(0);
		post.removeQualification(post.getQualifications().get(0));
		entityManager.flush();

		assertThat(rows("jobs")).isOne();
		assertDetailRows(1, 1, 2, 2);
	}

	/** The rest of the app will save an edited job as a new object with the same id. */
	@Test
	void savingAnEditedJobReplacesItsDetails() {
		JpaJobEntity job = save(job(null));
		Long postId = job.getPosts().get(0).getId();
		entityManager.clear();

		entityManager.merge(new JpaJobEntity(job.getId(), "SSC", "01/2026", "New title", null, null, null,
				"https://example.gov.in", null, null, null, JobStatus.CLOSED, null, job.getCreatedBy(),
				List.of(new JpaJobPostEntity(postId, "Clerk", 6, 18, 27, LocalDate.of(2026, 1, 1), AllowedGender.ANY,
						null, null, null, null, List.of(),
						Set.of(new AgeRelaxationEmbeddable(AgeRelaxationGroup.SC, 7)))),
				Set.of(new JobFeeEmbeddable(FeeCategory.GEN, FeeGender.MALE, 250))));
		entityManager.flush();
		entityManager.clear();

		JpaJobEntity loaded = entityManager.find(JpaJobEntity.class, job.getId());
		assertThat(loaded.getTitle()).isEqualTo("New title");
		assertThat(loaded.getFees()).containsExactly(new JobFeeEmbeddable(FeeCategory.GEN, FeeGender.MALE, 250));
		assertThat(loaded.getPosts()).singleElement().satisfies(post -> {
			assertThat(post.getId()).isEqualTo(postId);
			assertThat(post.getVacancies()).isEqualTo(6);
			assertThat(post.getAgeRelaxations())
					.containsExactly(new AgeRelaxationEmbeddable(AgeRelaxationGroup.SC, 7));
		});
		assertDetailRows(1, 0, 1, 1);
	}

	@Test
	void tenthAndTwelfthAreStoredAs10thAnd12th() {
		Long userId = saveUser();
		save(new JpaUserQualificationEntity(null, userId, QualificationLevel.TENTH, null, null, null, null,
				QualificationStatus.COMPLETED));
		save(new JpaUserQualificationEntity(null, userId, QualificationLevel.TWELFTH, null, null, null, null,
				QualificationStatus.COMPLETED));
		save(job(null));

		assertThat(jdbc.queryForList("SELECT level FROM user_qualifications ORDER BY id", String.class))
				.containsExactly("10TH", "12TH");
		assertThat(jdbc.queryForList("SELECT level FROM post_qualifications ORDER BY id", String.class))
				.containsExactly("10TH", "12TH", "UG");
	}

	@Test
	void userJob() {
		UserJobId id = new UserJobId(saveUser(), save(job(null)).getId());

		assertReloads(new JpaUserJobEntity(id, TIME), id);
		assertThat(jdbc.queryForMap("SELECT user_id, job_id FROM user_jobs"))
				.containsEntry("user_id", id.userId()).containsEntry("job_id", id.jobId());
	}

	@Test
	void messageTemplate() {
		assertReloads(new JpaMessageTemplateEntity(null, Channel.WHATSAPP, "job_digest", TemplateCategory.MARKETING,
				TemplateApprovalStatus.PENDING, LONG_TEXT), null);
	}

	@Test
	void campaign() {
		JpaJobEntity job = save(job(null));
		JpaCampaignEntity saved = new JpaCampaignEntity(null, job.getId(), job.getCreatedBy(), JSON, TIME,
				CampaignStatus.QUEUED);
		JpaCampaignEntity loaded = saveAndReload(saved, null);

		assertThat(loaded).usingRecursiveComparison().ignoringFields("audienceFilter").isEqualTo(saved);
		assertSameJson(loaded.getAudienceFilter());
		assertStoredAsJsonObject("campaigns", "audience_filter");
	}

	@Test
	void notification() {
		JpaJobEntity job = save(job(null));
		Long campaignId = save(new JpaCampaignEntity(null, job.getId(), job.getCreatedBy(), null, null,
				CampaignStatus.DRAFT)).getId();
		Long templateId = save(new JpaMessageTemplateEntity(null, Channel.EMAIL, "job_alert",
				TemplateCategory.UTILITY, TemplateApprovalStatus.APPROVED, "Hello")).getId();

		assertReloads(new JpaNotificationEntity(null, campaignId, saveUser(), templateId, Channel.EMAIL,
				NotificationStatus.FAILED, "provider-1", LONG_TEXT, 3, TIME), null);
	}

	@Test
	void auditLog() {
		assertReloads(new JpaAuditLogEntity(null, saveAdmin(), "EXPORT", "job", 42L, TIME), null);
		assertReloads(new JpaAuditLogEntity(null, saveAdmin(), "EXPORT", "students", null, TIME), null);
	}

	private JpaJobEntity job(Long sourceDocumentId) {
		JpaJobPostEntity clerk = new JpaJobPostEntity(null, "Clerk", 5, 18, 27, LocalDate.of(2026, 1, 1),
				AllowedGender.ANY, null, 25500, 81100, "Level 4",
				List.of(new JpaPostQualificationEntity(null, QualificationLevel.TENTH, null, null),
						new JpaPostQualificationEntity(null, QualificationLevel.TWELFTH, "Science",
								new BigDecimal("50.00"))),
				Set.of(new AgeRelaxationEmbeddable(AgeRelaxationGroup.SC, 5),
						new AgeRelaxationEmbeddable(AgeRelaxationGroup.PWBD, 10)));
		JpaJobPostEntity officer = new JpaJobPostEntity(null, "Officer", null, null, null, null, AllowedGender.FEMALE,
				"BR", null, null, null,
				List.of(new JpaPostQualificationEntity(null, QualificationLevel.UG, null, new BigDecimal("60.50"))),
				Set.of(new AgeRelaxationEmbeddable(AgeRelaxationGroup.EX_SERVICEMAN, 3)));
		return new JpaJobEntity(null, "SSC", "01/2026", "Combined exam", LocalDate.of(2026, 1, 1),
				LocalDate.of(2026, 1, 31), LocalDate.of(2026, 3, 1), "https://example.gov.in",
				"https://example.gov.in/a.pdf", LONG_TEXT, LONG_TEXT, JobStatus.PUBLISHED, sourceDocumentId, saveAdmin(),
				List.of(clerk, officer), Set.of(new JobFeeEmbeddable(FeeCategory.ANY, FeeGender.FEMALE, 0),
						new JobFeeEmbeddable(FeeCategory.GEN, FeeGender.MALE, 100)));
	}

	private Long saveUser() {
		return save(new JpaUserEntity(null, "google-" + System.nanoTime(), "a@example.com", "A", null, null, null,
				UserStatus.ACTIVE, TIME)).getId();
	}

	private Long saveAdmin() {
		return save(new JpaAdminEntity(null, "admin-" + System.nanoTime() + "@example.com", AdminRole.EDITOR)).getId();
	}

	private <T> T save(T entity) {
		entityManager.persist(entity);
		entityManager.flush();
		return entity;
	}

	/** Clears the cache first, so the entity really comes from the database. */
	@SuppressWarnings("unchecked")
	private <T> T saveAndReload(T entity, Object id) {
		save(entity);
		Object key = id != null ? id
				: entityManager.getEntityManagerFactory().getPersistenceUnitUtil().getIdentifier(entity);
		entityManager.clear();
		T loaded = (T) entityManager.find(entity.getClass(), key);
		assertThat(loaded).isNotNull().isNotSameAs(entity);
		return loaded;
	}

	private void assertReloads(Object entity, Object id) {
		assertThat(saveAndReload(entity, id)).usingRecursiveComparison().isEqualTo(entity);
	}

	/** MySQL may change the spacing and key order, so the content is compared. */
	private static void assertSameJson(String actual) {
		JsonMapper mapper = new JsonMapper();
		assertThat(mapper.readTree(actual)).isEqualTo(mapper.readTree(JSON));
	}

	/** A JSON object starts with a brace. JSON saved by mistake as one quoted string starts with a quote. */
	private void assertStoredAsJsonObject(String table, String column) {
		assertThat(jdbc.queryForObject("SELECT CAST(" + column + " AS CHAR(500)) FROM " + table, String.class).strip())
				.startsWith("{");
	}

	private void assertDetailRows(int posts, int qualifications, int relaxations, int fees) {
		assertThat(rows("job_posts")).isEqualTo(posts);
		assertThat(rows("post_qualifications")).isEqualTo(qualifications);
		assertThat(rows("post_age_relaxations")).isEqualTo(relaxations);
		assertThat(rows("job_fees")).isEqualTo(fees);
	}

	private int rows(String table) {
		return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
	}
}
