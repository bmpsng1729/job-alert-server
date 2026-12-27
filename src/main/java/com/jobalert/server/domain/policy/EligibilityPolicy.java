package com.jobalert.server.domain.policy;

import com.jobalert.server.domain.model.AgeRelaxation;
import com.jobalert.server.domain.model.AgeRelaxationGroup;
import com.jobalert.server.domain.model.AllowedGender;
import com.jobalert.server.domain.model.Category;
import com.jobalert.server.domain.model.EligiblePost;
import com.jobalert.server.domain.model.JobPost;
import com.jobalert.server.domain.model.PostQualification;
import com.jobalert.server.domain.model.Profile;
import com.jobalert.server.domain.model.Qualification;
import com.jobalert.server.domain.model.QualificationMatch;
import com.jobalert.server.domain.model.QualificationStatus;
import java.time.LocalDate;
import java.time.Period;

/** Decides whether a student may apply for a post. */
public final class EligibilityPolicy {

	private EligibilityPolicy() {
	}

	public static boolean isEligible(Profile student, JobPost post) {
		return genderMatches(student, post)
				&& stateMatches(student, post)
				&& ageMatches(student, post)
				&& findQualificationMatch(student, post) != null;
	}

	/** Shows which of the student's details match the post. Call this only for a post they are eligible for. */
	public static EligiblePost explain(Profile student, JobPost post) {
		Integer age = null;
		if (post.ageAsOn() != null) {
			age = Period.between(student.dob(), post.ageAsOn()).getYears();
		}
		return new EligiblePost(post, findQualificationMatch(student, post), findAgeRelaxation(student, post), age,
				student.gender(), student.stateCode());
	}

	private static boolean genderMatches(Profile student, JobPost post) {
		if (post.genderAllowed() == AllowedGender.ANY) {
			return true;
		}
		return post.genderAllowed().name().equals(student.gender().name());
	}

	private static boolean stateMatches(Profile student, JobPost post) {
		return post.stateCode() == null || post.stateCode().equals(student.stateCode());
	}

	/** The age counts on the date in the notification, not today. */
	private static boolean ageMatches(Profile student, JobPost post) {
		LocalDate ageAsOn = post.ageAsOn();

		if (post.minAge() != null) {
			LocalDate reachesMinAge = student.dob().plusYears(post.minAge());
			if (reachesMinAge.isAfter(ageAsOn)) {
				return false;
			}
		}

		if (post.maxAge() != null) {
			// With a maximum of 27, the 27th birthday must come after the date. This is how notifications
			// usually state it: "born not earlier than 02-01-1999" for 27 years on 01-01-2026.
			int maxAge = post.maxAge();
			AgeRelaxation relaxation = findAgeRelaxation(student, post);
			if (relaxation != null) {
				maxAge = maxAge + relaxation.extraYears();
			}
			LocalDate reachesMaxAge = student.dob().plusYears(maxAge);
			if (!reachesMaxAge.isAfter(ageAsOn)) {
				return false;
			}
		}
		return true;
	}

	/** Relaxations are not added together. Returns the largest one that applies, or null when none does. */
	private static AgeRelaxation findAgeRelaxation(Profile student, JobPost post) {
		AgeRelaxation largest = null;
		for (AgeRelaxation relaxation : post.ageRelaxations()) {
			if (belongsTo(student, relaxation.appliesTo())
					&& (largest == null || relaxation.extraYears() > largest.extraYears())) {
				largest = relaxation;
			}
		}
		return largest;
	}

	private static boolean belongsTo(Profile student, AgeRelaxationGroup group) {
		return switch (group) {
			case OBC_NCL -> student.category() == Category.OBC_NCL;
			case SC -> student.category() == Category.SC;
			case ST -> student.category() == Category.ST;
			case PWBD -> student.pwbd();
			case EX_SERVICEMAN -> student.exServiceman();
		};
	}

	/** Any one qualification is enough. Returns the first match, or null when there is none. */
	private static QualificationMatch findQualificationMatch(Profile student, JobPost post) {
		for (PostQualification needed : post.qualifications()) {
			for (Qualification owned : student.qualifications()) {
				if (qualificationMatches(owned, needed)) {
					return new QualificationMatch(needed, owned);
				}
			}
		}
		return null;
	}

	/**
	 * Marks are not checked for now, because the profile form does not ask students for them. The website shows the
	 * minimum marks, so students can check them. To check marks again, use the commented lines below.
	 */
	private static boolean qualificationMatches(Qualification owned, PostQualification needed) {
		if (owned.status() != QualificationStatus.COMPLETED) {
			return false;
		}

		// A higher level proves a lower one was passed, but not its subject.
		if (owned.level() != needed.level()) {
			// boolean onlyLevelNeeded = needed.discipline() == null && needed.minPercentage() == null;
			boolean onlyLevelNeeded = needed.discipline() == null;
			return onlyLevelNeeded && QualificationPolicy.includes(owned.level(), needed.level());
		}

		if (needed.discipline() != null && !needed.discipline().equalsIgnoreCase(owned.discipline())) {
			return false;
		}
		// if (needed.minPercentage() != null) {
		// 	return owned.percentage() != null && owned.percentage().compareTo(needed.minPercentage()) >= 0;
		// }
		return true;
	}
}
