package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.EligiblePost;
import com.jobalert.server.domain.model.Job;
import com.jobalert.server.domain.model.JobDetails;
import com.jobalert.server.domain.model.StudentJobDetails;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** One job in full. fee is this student's fee in rupees: 0 means free, null means not stated. */
public record StudentJobDetailsResponse(Long id, String organisation, String advtNo, String title,
		LocalDate applyStart, LocalDate applyEnd, LocalDate examDate, String officialUrl, String notificationPdfUrl,
		List<String> documentsRequired, List<String> howToApply, Instant appliedAt, boolean closed, Integer fee,
		List<ExplainedPostResponse> eligiblePosts) {

	public static StudentJobDetailsResponse of(StudentJobDetails studentJob) {
		List<ExplainedPostResponse> posts = new ArrayList<>();
		for (EligiblePost post : studentJob.eligiblePosts()) {
			posts.add(ExplainedPostResponse.of(post));
		}
		JobDetails details = studentJob.details();
		Job job = details.job();
		return new StudentJobDetailsResponse(job.id(), job.organisation(), job.advtNo(), job.title(),
				job.applyStart(), job.applyEnd(), job.examDate(), details.officialUrl(), details.notificationPdfUrl(),
				splitLines(details.documentsRequired()), splitLines(details.howToApply()), studentJob.appliedAt(),
				studentJob.closed(), studentJob.fee(), posts);
	}

	/** The database keeps these texts with one item on each line. Empty lines are left out. */
	private static List<String> splitLines(String text) {
		List<String> items = new ArrayList<>();
		if (text == null) {
			return items;
		}
		for (String line : text.split("\n")) {
			if (!line.isBlank()) {
				items.add(line.strip());
			}
		}
		return items;
	}
}
