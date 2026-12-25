package com.jobalert.server.domain.model;

import java.util.List;

/** One page of a student's job list. Pages start at 0. The totals count the whole list, and the counts cover all three lists. */
public record StudentJobPage(List<StudentJob> jobs, int page, int size, int totalJobs, int totalPages,
		JobCounts counts) {
}
