package com.jobalert.server.domain.policy;

import com.jobalert.server.domain.model.Qualification;
import com.jobalert.server.domain.model.QualificationLevel;
import com.jobalert.server.domain.model.QualificationStatus;
import java.util.ArrayList;
import java.util.List;

/** Decides which qualification levels include which others. */
public final class QualificationPolicy {

	private QualificationPolicy() {
	}

	/** ITI and Diploma can follow 10th, so they do not prove a 12th pass. */
	public static boolean includes(QualificationLevel higher, QualificationLevel lower) {
		return switch (higher) {
			case TENTH -> false;
			case TWELFTH, ITI, DIPLOMA -> lower == QualificationLevel.TENTH;
			case UG -> lower == QualificationLevel.TENTH || lower == QualificationLevel.TWELFTH;
			case PG -> lower == QualificationLevel.UG || includes(QualificationLevel.UG, lower);
			case PHD -> lower == QualificationLevel.PG || includes(QualificationLevel.PG, lower);
		};
	}

	/** The level itself and every level it includes. A student with this level can apply for posts that need these. */
	public static List<QualificationLevel> findUsableLevels(QualificationLevel level) {
		List<QualificationLevel> result = new ArrayList<>();
		for (QualificationLevel other : QualificationLevel.values()) {
			if (other == level || includes(level, other)) {
				result.add(other);
			}
		}
		return result;
	}

	/** The levels that include this one. */
	public static List<QualificationLevel> findHigherLevels(QualificationLevel level) {
		List<QualificationLevel> result = new ArrayList<>();
		for (QualificationLevel other : QualificationLevel.values()) {
			if (includes(other, level)) {
				result.add(other);
			}
		}
		return result;
	}

	/** The completed qualifications, without those that a higher completed one includes. */
	public static List<Qualification> findHighest(List<Qualification> qualifications) {
		List<Qualification> result = new ArrayList<>();
		for (Qualification qualification : qualifications) {
			boolean completed = qualification.status() == QualificationStatus.COMPLETED;
			if (completed && !hasHigher(qualifications, qualification.level())) {
				result.add(qualification);
			}
		}
		return result;
	}

	private static boolean hasHigher(List<Qualification> qualifications, QualificationLevel level) {
		for (Qualification other : qualifications) {
			if (other.status() == QualificationStatus.COMPLETED && includes(other.level(), level)) {
				return true;
			}
		}
		return false;
	}
}
