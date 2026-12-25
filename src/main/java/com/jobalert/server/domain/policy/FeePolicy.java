package com.jobalert.server.domain.policy;

import com.jobalert.server.domain.model.FeeCategory;
import com.jobalert.server.domain.model.FeeGender;
import com.jobalert.server.domain.model.JobFee;
import com.jobalert.server.domain.model.Profile;
import java.util.List;

/** Works out the application fee of one student. */
public final class FeePolicy {

	private FeePolicy() {
	}

	/**
	 * Returns the fee for the student, or null when no fee row covers them.
	 * A row for the student's own category or gender wins over the general row. If there is one row for the
	 * category and another for the gender, the lower fee counts: "women and SC pay nothing" frees both groups.
	 */
	public static Integer findFee(Profile student, List<JobFee> fees) {
		Integer exactFee = null;
		Integer partlyMatchingFee = null;
		Integer generalFee = null;

		for (JobFee fee : fees) {
			boolean anyCategory = fee.category() == FeeCategory.ANY;
			boolean anyGender = fee.gender() == FeeGender.ANY;
			boolean sameCategory = fee.category().name().equals(student.category().name());
			boolean sameGender = fee.gender().name().equals(student.gender().name());

			if (sameCategory && sameGender) {
				exactFee = fee.amount();
			} else if ((sameCategory && anyGender) || (anyCategory && sameGender)) {
				if (partlyMatchingFee == null || fee.amount() < partlyMatchingFee) {
					partlyMatchingFee = fee.amount();
				}
			} else if (anyCategory && anyGender) {
				generalFee = fee.amount();
			}
		}

		if (exactFee != null) {
			return exactFee;
		}
		if (partlyMatchingFee != null) {
			return partlyMatchingFee;
		}
		return generalFee;
	}
}
