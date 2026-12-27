package com.jobalert.server.domain.policy;

import static org.assertj.core.api.Assertions.assertThat;

import com.jobalert.server.domain.model.AgeRelaxation;
import com.jobalert.server.domain.model.AgeRelaxationGroup;
import com.jobalert.server.domain.model.AllowedGender;
import com.jobalert.server.domain.model.Category;
import com.jobalert.server.domain.model.Gender;
import com.jobalert.server.domain.model.JobPost;
import com.jobalert.server.domain.model.PostQualification;
import com.jobalert.server.domain.model.Profile;
import com.jobalert.server.domain.model.Qualification;
import com.jobalert.server.domain.model.QualificationLevel;
import com.jobalert.server.domain.model.QualificationStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class EligibilityPolicyTests {

	private static final LocalDate AGE_AS_ON = LocalDate.of(2026, 1, 1);
	private static final LocalDate AGED_22 = LocalDate.of(2003, 6, 1);
	private static final Qualification GRADUATE = completed(QualificationLevel.UG, "Civil Engineering", "60");

	@Test
	void genderMustBeAllowed() {
		assertThat(genderFits(Gender.FEMALE, AllowedGender.FEMALE)).isTrue();
		assertThat(genderFits(Gender.MALE, AllowedGender.FEMALE)).isFalse();
		assertThat(genderFits(Gender.TRANSGENDER, AllowedGender.FEMALE)).isFalse();
		assertThat(genderFits(Gender.TRANSGENDER, AllowedGender.ANY)).isTrue();
	}

	@Test
	void stateMustMatchUnlessThePostIsForAllIndia() {
		assertThat(stateFits(null)).isTrue();
		assertThat(stateFits("JH")).isTrue();
		assertThat(stateFits("BR")).isFalse();
	}

	@Test
	void ageIsCountedOnTheDateOfTheNotification() {
		// The post is for ages 18 to 27.
		assertThat(ageFits("2008-01-01", Category.GEN, false)).isTrue();
		assertThat(ageFits("2008-01-02", Category.GEN, false)).isFalse();
		assertThat(ageFits("1999-01-02", Category.GEN, false)).isTrue();
		assertThat(ageFits("1999-01-01", Category.GEN, false)).isFalse();
	}

	@Test
	void onlyTheLargestAgeRelaxationCounts() {
		// SC gets 5 years and PwBD gets 10, so the limits are 32 and 37, never 42.
		assertThat(ageFits("1994-01-02", Category.SC, false)).isTrue();
		assertThat(ageFits("1994-01-01", Category.SC, false)).isFalse();
		assertThat(ageFits("1994-01-02", Category.ST, false)).isFalse();
		assertThat(ageFits("1989-01-02", Category.SC, true)).isTrue();
		assertThat(ageFits("1989-01-01", Category.SC, true)).isFalse();
	}

	@Test
	void aPostWithoutAgeLimitsIsOpenToEveryAge() {
		JobPost post = new JobPost(1L, "Clerk", null, null, null, null, AllowedGender.ANY, null, null, null, null,
				List.of(new PostQualification(QualificationLevel.TENTH, null, null)), List.of());

		assertThat(EligibilityPolicy.isEligible(
				student(Gender.MALE, Category.GEN, LocalDate.of(1950, 1, 1), false, GRADUATE), post)).isTrue();
	}

	@Test
	void aHigherQualificationIncludesTheLowerOnes() {
		assertThat(levelFits(QualificationLevel.UG, QualificationLevel.TENTH)).isTrue();
		assertThat(levelFits(QualificationLevel.UG, QualificationLevel.TWELFTH)).isTrue();
		assertThat(levelFits(QualificationLevel.PHD, QualificationLevel.UG)).isTrue();
		assertThat(levelFits(QualificationLevel.ITI, QualificationLevel.TENTH)).isTrue();

		assertThat(levelFits(QualificationLevel.ITI, QualificationLevel.TWELFTH)).isFalse();
		assertThat(levelFits(QualificationLevel.DIPLOMA, QualificationLevel.TWELFTH)).isFalse();
		assertThat(levelFits(QualificationLevel.UG, QualificationLevel.DIPLOMA)).isFalse();
		assertThat(levelFits(QualificationLevel.TWELFTH, QualificationLevel.UG)).isFalse();
	}

	@Test
	void disciplineAndMarksMustMatch() {
		assertThat(qualifies(GRADUATE, needs(QualificationLevel.UG, "civil engineering", "60"))).isTrue();
		assertThat(qualifies(GRADUATE, needs(QualificationLevel.UG, "Law", null))).isFalse();
		// Marks are not checked for now
		assertThat(qualifies(GRADUATE, needs(QualificationLevel.UG, null, "99"))).isTrue();

		Qualification noDetails = completed(QualificationLevel.UG, null, null);
		assertThat(qualifies(noDetails, needs(QualificationLevel.UG, null, null))).isTrue();
		assertThat(qualifies(noDetails, needs(QualificationLevel.UG, "Law", null))).isFalse();
		assertThat(qualifies(noDetails, needs(QualificationLevel.UG, null, "50"))).isTrue();
	}

	@Test
	void aHigherQualificationDoesNotProveLowerSubjects() {
		assertThat(qualifies(GRADUATE, needs(QualificationLevel.TWELFTH, null, "50"))).isTrue();
		assertThat(qualifies(GRADUATE, needs(QualificationLevel.TWELFTH, "Civil Engineering", null))).isFalse();
	}

	@Test
	void aQualificationStillBeingStudiedDoesNotCount() {
		Qualification pursuing = new Qualification(QualificationLevel.UG, null, null, null, null,
				QualificationStatus.PURSUING);

		assertThat(qualifies(pursuing, needs(QualificationLevel.UG, null, null))).isFalse();
		assertThat(qualifies(pursuing, needs(QualificationLevel.TENTH, null, null))).isFalse();
	}

	@Test
	void anyOneOfTheQualificationsIsEnough() {
		assertThat(qualifies(GRADUATE, needs(QualificationLevel.ITI, null, null),
				needs(QualificationLevel.UG, null, null))).isTrue();
	}

	private static boolean genderFits(Gender gender, AllowedGender allowed) {
		return EligibilityPolicy.isEligible(student(gender, Category.GEN, AGED_22, false, GRADUATE),
				post(allowed, null, needs(QualificationLevel.UG, null, null)));
	}

	private static boolean stateFits(String postState) {
		return EligibilityPolicy.isEligible(student(Gender.MALE, Category.GEN, AGED_22, false, GRADUATE),
				post(AllowedGender.ANY, postState, needs(QualificationLevel.UG, null, null)));
	}

	private static boolean ageFits(String dob, Category category, boolean pwbd) {
		return EligibilityPolicy.isEligible(student(Gender.MALE, category, LocalDate.parse(dob), pwbd, GRADUATE),
				post(AllowedGender.ANY, null, needs(QualificationLevel.UG, null, null)));
	}

	private static boolean levelFits(QualificationLevel owned, QualificationLevel needed) {
		return qualifies(completed(owned, null, null), needs(needed, null, null));
	}

	private static boolean qualifies(Qualification owned, PostQualification... needed) {
		return EligibilityPolicy.isEligible(student(Gender.MALE, Category.GEN, AGED_22, false, owned),
				post(AllowedGender.ANY, null, needed));
	}

	private static Qualification completed(QualificationLevel level, String discipline, String percentage) {
		return new Qualification(level, discipline, null, null, number(percentage), QualificationStatus.COMPLETED);
	}

	private static PostQualification needs(QualificationLevel level, String discipline, String minPercentage) {
		return new PostQualification(level, discipline, number(minPercentage));
	}

	private static BigDecimal number(String text) {
		return text == null ? null : new BigDecimal(text);
	}

	private static Profile student(Gender gender, Category category, LocalDate dob, boolean pwbd,
			Qualification qualification) {
		return new Profile(1L, dob, gender, category, "JH", "Ranchi", pwbd, false, List.of(qualification), null);
	}

	private static JobPost post(AllowedGender gender, String state, PostQualification... qualifications) {
		return new JobPost(1L, "Clerk", null, 18, 27, AGE_AS_ON, gender, state, null, null, null,
				List.of(qualifications), List.of(new AgeRelaxation(AgeRelaxationGroup.SC, 5),
						new AgeRelaxation(AgeRelaxationGroup.PWBD, 10)));
	}
}
