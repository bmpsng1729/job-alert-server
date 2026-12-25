package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.JobCounts;
import com.jobalert.server.domain.model.StudentJob;
import com.jobalert.server.domain.model.StudentJobPage;
import java.util.ArrayList;
import java.util.List;

/** One page of the job list. The totals count the whole list, and the counts cover all three lists. */
public record StudentJobPageResponse(List<StudentJobResponse> jobs, int page, int size, int totalJobs,
		int totalPages, JobCounts counts) {

	public static StudentJobPageResponse of(StudentJobPage page) {
		List<StudentJobResponse> jobs = new ArrayList<>();
		for (StudentJob job : page.jobs()) {
			jobs.add(StudentJobResponse.of(job));
		}
		return new StudentJobPageResponse(jobs, page.page(), page.size(), page.totalJobs(), page.totalPages(),
				page.counts());
	}
}
