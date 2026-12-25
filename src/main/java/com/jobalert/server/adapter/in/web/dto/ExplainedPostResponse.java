package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.EligiblePost;
import com.jobalert.server.domain.model.JobPost;

/** A post the student may apply for, and why. Pay is in rupees a month, and null when it is not stated. */
public record ExplainedPostResponse(Long id, String postName, Integer vacancies, Integer salaryMin, Integer salaryMax,
		String payLevel, EligibilityChecksResponse checks) {

	public static ExplainedPostResponse of(EligiblePost eligiblePost) {
		JobPost post = eligiblePost.post();
		return new ExplainedPostResponse(post.id(), post.postName(), post.vacancies(), post.salaryMin(),
				post.salaryMax(), post.payLevel(), EligibilityChecksResponse.of(eligiblePost));
	}
}
