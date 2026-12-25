package com.jobalert.server.adapter.out.repository.entity;

import static org.assertj.core.api.Assertions.assertThat;

import com.jobalert.server.domain.model.QualificationLevel;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

/** Compares the enum of every mapped field with the CHECK constraint of its column. */
class EnumValuesTests {

	private static final Pattern TABLE = Pattern.compile("CREATE TABLE (\\w+) \\((.*?)\\n\\);", Pattern.DOTALL);
	private static final Pattern ALLOWED_VALUES = Pattern.compile("CHECK \\((\\w+) IN \\(([^)]*)\\)\\)");

	private final QualificationLevelConverter levels = new QualificationLevelConverter();

	@Test
	void everyEnumMatchesItsCheckConstraint() throws Exception {
		Map<String, Set<String>> enums = new TreeMap<>();
		enums.put("users.status", values(JpaUserEntity.class, "status"));
		enums.put("user_profiles.gender", values(JpaUserProfileEntity.class, "gender"));
		enums.put("user_profiles.category", values(JpaUserProfileEntity.class, "category"));
		enums.put("user_qualifications.level", values(JpaUserQualificationEntity.class, "level"));
		enums.put("user_qualifications.status", values(JpaUserQualificationEntity.class, "status"));
		enums.put("consents.purpose", values(JpaConsentEntity.class, "purpose"));
		enums.put("admins.role", values(JpaAdminEntity.class, "role"));
		enums.put("source_documents.status", values(JpaSourceDocumentEntity.class, "status"));
		enums.put("jobs.status", values(JpaJobEntity.class, "status"));
		enums.put("job_posts.gender_allowed", values(JpaJobPostEntity.class, "genderAllowed"));
		enums.put("post_qualifications.level", values(JpaPostQualificationEntity.class, "level"));
		enums.put("post_age_relaxations.applies_to", values(AgeRelaxationEmbeddable.class, "appliesTo"));
		enums.put("job_fees.category", values(JobFeeEmbeddable.class, "category"));
		enums.put("job_fees.gender", values(JobFeeEmbeddable.class, "gender"));
		enums.put("message_templates.channel", values(JpaMessageTemplateEntity.class, "channel"));
		enums.put("message_templates.category", values(JpaMessageTemplateEntity.class, "category"));
		enums.put("message_templates.approval_status", values(JpaMessageTemplateEntity.class, "approvalStatus"));
		enums.put("campaigns.status", values(JpaCampaignEntity.class, "status"));
		enums.put("notifications.channel", values(JpaNotificationEntity.class, "channel"));
		enums.put("notifications.status", values(JpaNotificationEntity.class, "status"));

		assertThat(enums).isEqualTo(checkConstraints());
	}

	@Test
	void everyLevelConvertsBothWays() {
		for (QualificationLevel level : QualificationLevel.values()) {
			assertThat(levels.convertToEntityAttribute(levels.convertToDatabaseColumn(level))).isEqualTo(level);
		}
		assertThat(levels.convertToDatabaseColumn(null)).isNull();
		assertThat(levels.convertToEntityAttribute(null)).isNull();
	}

	/** The values as stored in the database. */
	private Set<String> values(Class<?> type, String field) throws NoSuchFieldException {
		return Arrays.stream(type.getDeclaredField(field).getType().getEnumConstants())
				.map(value -> value instanceof QualificationLevel level
						? levels.convertToDatabaseColumn(level) : ((Enum<?>) value).name())
				.collect(Collectors.toSet());
	}

	private static Map<String, Set<String>> checkConstraints() throws IOException {
		String sql = new ClassPathResource("db/migration/V1__create_tables.sql")
				.getContentAsString(StandardCharsets.UTF_8).replace("\r\n", "\n");
		Map<String, Set<String>> found = new TreeMap<>();
		Matcher table = TABLE.matcher(sql);
		while (table.find()) {
			Matcher check = ALLOWED_VALUES.matcher(table.group(2));
			while (check.find()) {
				found.put(table.group(1) + "." + check.group(1),
						Arrays.stream(check.group(2).split(",")).map(value -> value.strip().replace("'", ""))
								.collect(Collectors.toSet()));
			}
		}
		return found;
	}
}
