package com.jobalert.server.domain.model;

import java.time.LocalDate;
import java.util.List;

/** A government job. The dates are null when the notification does not state them. */
public record Job(Long id, String organisation, String advtNo, String title, LocalDate applyStart, LocalDate applyEnd,
		LocalDate examDate, String officialUrl, JobStatus status, List<JobPost> posts) {
}
