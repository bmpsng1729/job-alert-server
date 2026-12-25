package com.jobalert.server.domain.policy;

import static org.assertj.core.api.Assertions.assertThat;

import com.jobalert.server.domain.model.Category;
import com.jobalert.server.domain.model.FeeCategory;
import com.jobalert.server.domain.model.FeeGender;
import com.jobalert.server.domain.model.Gender;
import com.jobalert.server.domain.model.JobFee;
import com.jobalert.server.domain.model.Profile;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class FeePolicyTests {

	private static final JobFee GENERAL = new JobFee(FeeCategory.ANY, FeeGender.ANY, 100);
	private static final JobFee WOMEN = new JobFee(FeeCategory.ANY, FeeGender.FEMALE, 0);
	private static final JobFee SC = new JobFee(FeeCategory.SC, FeeGender.ANY, 50);
	private static final JobFee SC_WOMEN = new JobFee(FeeCategory.SC, FeeGender.FEMALE, 25);

	@Test
	void theStudentsOwnGroupWinsOverTheGeneralFee() {
		List<JobFee> fees = List.of(WOMEN, SC, GENERAL);

		assertThat(FeePolicy.findFee(student(Gender.MALE, Category.GEN), fees)).isEqualTo(100);
		assertThat(FeePolicy.findFee(student(Gender.FEMALE, Category.GEN), fees)).isEqualTo(0);
		assertThat(FeePolicy.findFee(student(Gender.MALE, Category.SC), fees)).isEqualTo(50);
	}

	@Test
	void theLowerFeeCountsWhenCategoryAndGenderBothHaveOne() {
		Profile scWoman = student(Gender.FEMALE, Category.SC);

		assertThat(FeePolicy.findFee(scWoman, List.of(SC, WOMEN))).isEqualTo(0);
		assertThat(FeePolicy.findFee(scWoman, List.of(WOMEN, SC))).isEqualTo(0);
	}

	@Test
	void aRowForBothCategoryAndGenderWins() {
		assertThat(FeePolicy.findFee(student(Gender.FEMALE, Category.SC), List.of(WOMEN, SC_WOMEN, SC, GENERAL)))
				.isEqualTo(25);
	}

	@Test
	void theFeeIsUnknownWhenNoRowCoversTheStudent() {
		assertThat(FeePolicy.findFee(student(Gender.MALE, Category.GEN), List.of(SC, WOMEN, SC_WOMEN))).isNull();
		assertThat(FeePolicy.findFee(student(Gender.MALE, Category.GEN), List.of())).isNull();
	}

	private static Profile student(Gender gender, Category category) {
		return new Profile(1L, LocalDate.of(2001, 2, 3), gender, category, "JH", "Ranchi", false, false, List.of(),
				null);
	}
}
