package com.jobalert.server.domain.model;

import java.time.Instant;
import java.util.List;

/**
 * One job in full, as one student sees it. appliedAt is null until the student applies.
 * The fee is null when it is not stated for this student. closed means it is too late to apply.
 */
public record StudentJobDetails(JobDetails details, Instant appliedAt, boolean closed, Integer fee,
		List<EligiblePost> eligiblePosts) {
}
