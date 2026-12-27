package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.Job;
import com.jobalert.server.domain.model.JobDetails;
import com.jobalert.server.domain.model.JobFee;
import com.jobalert.server.domain.model.JobPost;
import com.jobalert.server.domain.model.JobStatus;
import com.jobalert.server.service.command.SaveJobCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** A new or edited job with its posts and fees. The links must be web addresses, because students click them. */
public record SaveJobRequest(
		@NotBlank(message = "organisation is required")
		@Size(max = 255, message = "organisation must be at most 255 characters")
		String organisation,

		@NotBlank(message = "advtNo is required")
		@Size(max = 100, message = "advtNo must be at most 100 characters")
		String advtNo,

		@NotBlank(message = "title is required")
		@Size(max = 255, message = "title must be at most 255 characters")
		String title,

		LocalDate applyStart,

		LocalDate applyEnd,

		LocalDate examDate,

		@NotNull(message = "officialUrl is required")
		@Pattern(regexp = "https?://\\S+", message = "officialUrl must start with http:// or https://")
		@Size(max = 2048, message = "officialUrl must be at most 2048 characters")
		String officialUrl,

		@Pattern(regexp = "https?://\\S+", message = "notificationPdfUrl must start with http:// or https://")
		@Size(max = 2048, message = "notificationPdfUrl must be at most 2048 characters")
		String notificationPdfUrl,

		@Size(max = 30, message = "Add at most 30 documents")
		List<@NotBlank(message = "A document cannot be empty")
				@Size(max = 500, message = "A document must be at most 500 characters") String> documentsRequired,

		@Size(max = 30, message = "Add at most 30 steps to apply")
		List<@NotBlank(message = "A step to apply cannot be empty")
				@Size(max = 500, message = "A step to apply must be at most 500 characters") String> howToApply,

		@NotNull(message = "status is required")
		@Pattern(regexp = "DRAFT|PUBLISHED|CLOSED", message = "status must be DRAFT, PUBLISHED or CLOSED")
		String status,

		@NotEmpty(message = "Add at least one post")
		@Size(max = 100, message = "Add at most 100 posts")
		List<@NotNull(message = "A post cannot be null") @Valid JobPostDto> posts,

		@Size(max = 28, message = "Add at most 28 fees")
		List<@NotNull(message = "A fee cannot be null") @Valid JobFeeDto> fees) {

	/** The job ID is null for a new job. */
	public SaveJobCommand toCommand(String adminEmail, Long jobId) {
		List<JobPost> postList = new ArrayList<>();
		for (JobPostDto post : posts) {
			postList.add(post.toDomain());
		}
		List<JobFee> feeList = new ArrayList<>();
		if (fees != null) {
			for (JobFeeDto fee : fees) {
				feeList.add(fee.toDomain());
			}
		}
		Job job = new Job(jobId, organisation.strip(), advtNo.strip(), title.strip(), applyStart, applyEnd, examDate,
				officialUrl, JobStatus.valueOf(status), postList);
		JobDetails details = new JobDetails(job, notificationPdfUrl, joinLines(howToApply),
				joinLines(documentsRequired), feeList);
		return new SaveJobCommand(adminEmail, details);
	}

	/** The database keeps these texts with one item on each line. */
	private static String joinLines(List<String> items) {
		if (items == null || items.isEmpty()) {
			return null;
		}
		return String.join("\n", items);
	}
}
