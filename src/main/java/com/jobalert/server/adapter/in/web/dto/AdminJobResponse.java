package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.Job;
import com.jobalert.server.domain.model.JobDetails;
import com.jobalert.server.domain.model.JobFee;
import com.jobalert.server.domain.model.JobPost;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** One job as an admin sees it, with the rules of its posts and all fees. */
public record AdminJobResponse(Long id, String organisation, String advtNo, String title, LocalDate applyStart,
		LocalDate applyEnd, LocalDate examDate, String officialUrl, String notificationPdfUrl,
		List<String> documentsRequired, List<String> howToApply, String status, List<JobPostDto> posts,
		List<JobFeeDto> fees) {

	public static AdminJobResponse of(JobDetails details) {
		Job job = details.job();
		List<JobPostDto> posts = new ArrayList<>();
		for (JobPost post : job.posts()) {
			posts.add(JobPostDto.of(post));
		}
		List<JobFeeDto> fees = new ArrayList<>();
		for (JobFee fee : details.fees()) {
			fees.add(JobFeeDto.of(fee));
		}
		return new AdminJobResponse(job.id(), job.organisation(), job.advtNo(), job.title(), job.applyStart(),
				job.applyEnd(), job.examDate(), job.officialUrl(), details.notificationPdfUrl(),
				StudentJobDetailsResponse.splitLines(details.documentsRequired()),
				StudentJobDetailsResponse.splitLines(details.howToApply()), job.status().name(), posts, fees);
	}
}
