package com.jobalert.server.domain.model;

import java.util.List;

/** One page of all jobs, for admins. Pages start at 0, and the totals count every page. */
public record JobPage(List<JobDetails> jobs, int page, int size, long totalJobs, int totalPages) {
}
