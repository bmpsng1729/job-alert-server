package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.JobPost;

/** A post the student may apply for. Pay is in rupees a month, and null when it is not stated. */
public record EligiblePostResponse(Long id, String postName, Integer vacancies, Integer salaryMin, Integer salaryMax,
		String payLevel) {

	public static EligiblePostResponse of(JobPost post) {
		return new EligiblePostResponse(post.id(), post.postName(), post.vacancies(), post.salaryMin(),
				post.salaryMax(), post.payLevel());
	}
}
