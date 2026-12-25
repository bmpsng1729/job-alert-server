package com.jobalert.server.domain.model;

import java.time.LocalDate;
import java.util.List;

/**
 * One post of a job, with its own eligibility rules. A student needs any one of the qualifications.
 * A null state means all India. Null ages mean no limit, and null pay means not stated.
 */
public record JobPost(Long id, String postName, Integer vacancies, Integer minAge, Integer maxAge, LocalDate ageAsOn,
		AllowedGender genderAllowed, String stateCode, Integer salaryMin, Integer salaryMax, String payLevel,
		List<PostQualification> qualifications, List<AgeRelaxation> ageRelaxations) {
}
