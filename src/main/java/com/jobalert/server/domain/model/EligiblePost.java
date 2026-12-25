package com.jobalert.server.domain.model;

/**
 * A post the student may apply for, with the student's details that match its rules.
 * The age relaxation is null when none applies. The age is null when the post has no date to count it on.
 */
public record EligiblePost(JobPost post, QualificationMatch qualification, AgeRelaxation ageRelaxation,
		Integer studentAge, Gender studentGender, String studentStateCode) {
}
