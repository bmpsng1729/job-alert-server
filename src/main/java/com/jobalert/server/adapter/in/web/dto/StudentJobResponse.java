package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.Job;
import com.jobalert.server.domain.model.JobPost;
import com.jobalert.server.domain.model.StudentJob;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** One row of the job list. startingPay is the best starting pay among the eligible posts. */
public record StudentJobResponse(Long id, String organisation, String advtNo, String title, LocalDate applyStart,
		LocalDate applyEnd, LocalDate examDate, String officialUrl, Instant appliedAt, Integer startingPay,
		List<EligiblePostResponse> eligiblePosts) {

	public static StudentJobResponse of(StudentJob studentJob) {
		List<EligiblePostResponse> posts = new ArrayList<>();
		for (JobPost post : studentJob.eligiblePosts()) {
			posts.add(EligiblePostResponse.of(post));
		}
		Job job = studentJob.job();
		return new StudentJobResponse(job.id(), job.organisation(), job.advtNo(), job.title(), job.applyStart(),
				job.applyEnd(), job.examDate(), job.officialUrl(), studentJob.appliedAt(), studentJob.startingPay(), posts);
	}
}
