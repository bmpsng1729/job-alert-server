package com.jobalert.server.domain.model;

import java.time.Instant;
import java.util.List;

/** A job as one student sees it. appliedAt is null until the student applies. */
public record StudentJob(Job job, Instant appliedAt, List<JobPost> eligiblePosts) {

	/** The best starting pay among the eligible posts, or null when none is stated. */
	public Integer startingPay() {
		Integer best = null;
		for (JobPost post : eligiblePosts) {
			Integer pay = post.salaryMin();
			if (pay != null && (best == null || pay > best)) {
				best = pay;
			}
		}
		return best;
	}
}
