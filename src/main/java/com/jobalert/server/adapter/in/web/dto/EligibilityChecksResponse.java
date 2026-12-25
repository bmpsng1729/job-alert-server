package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.AgeRelaxation;
import com.jobalert.server.domain.model.EligiblePost;
import com.jobalert.server.domain.model.JobPost;
import com.jobalert.server.domain.model.PostQualification;
import com.jobalert.server.domain.model.Qualification;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Why the student is eligible: each rule of the post next to the student's own value (your...).
 * A null rule means there is no such limit. extraYears is the age relaxation the student gets.
 */
public record EligibilityChecksResponse(
		String neededLevel, String neededDiscipline, BigDecimal neededPercentage,
		String yourLevel, String yourDiscipline, BigDecimal yourPercentage,
		Integer minAge, Integer maxAge, LocalDate ageAsOn, String relaxationGroup, Integer extraYears, Integer yourAge,
		String genderAllowed, String yourGender,
		String stateCode, String yourStateCode) {

	public static EligibilityChecksResponse of(EligiblePost eligiblePost) {
		JobPost post = eligiblePost.post();
		PostQualification needed = eligiblePost.qualification().needed();
		Qualification owned = eligiblePost.qualification().owned();

		String relaxationGroup = null;
		Integer extraYears = null;
		AgeRelaxation relaxation = eligiblePost.ageRelaxation();
		if (relaxation != null) {
			relaxationGroup = relaxation.appliesTo().name();
			extraYears = relaxation.extraYears();
		}

		return new EligibilityChecksResponse(
				QualificationDto.levelToText(needed.level()), needed.discipline(), needed.minPercentage(),
				QualificationDto.levelToText(owned.level()), owned.discipline(), owned.percentage(),
				post.minAge(), post.maxAge(), post.ageAsOn(), relaxationGroup, extraYears, eligiblePost.studentAge(),
				post.genderAllowed().name(), eligiblePost.studentGender().name(),
				post.stateCode(), eligiblePost.studentStateCode());
	}
}
