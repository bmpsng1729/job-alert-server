package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.JobDetails;
import com.jobalert.server.domain.model.JobPage;
import java.util.ArrayList;
import java.util.List;

/** One page of all jobs. The totals count every page. */
public record AdminJobPageResponse(List<AdminJobResponse> jobs, int page, int size, long totalJobs, int totalPages) {

	public static AdminJobPageResponse of(JobPage page) {
		List<AdminJobResponse> jobs = new ArrayList<>();
		for (JobDetails job : page.jobs()) {
			jobs.add(AdminJobResponse.of(job));
		}
		return new AdminJobPageResponse(jobs, page.page(), page.size(), page.totalJobs(), page.totalPages());
	}
}
