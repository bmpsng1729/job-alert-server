package com.jobalert.server.adapter.in.web;

import com.jobalert.server.adapter.in.web.dto.AdminJobPageResponse;
import com.jobalert.server.adapter.in.web.dto.AdminJobResponse;
import com.jobalert.server.adapter.in.web.dto.SaveJobRequest;
import com.jobalert.server.domain.model.JobDetails;
import com.jobalert.server.domain.model.JobPage;
import com.jobalert.server.domain.model.JobStatus;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.port.in.AdminJobUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/jobs")
@Tag(name = "Admin: jobs", description = "Only for admins. All jobs, including drafts.")
public class AdminJobController {

	private final AdminJobUseCase adminJobUseCase;

	public AdminJobController(AdminJobUseCase adminJobUseCase) {
		this.adminJobUseCase = adminJobUseCase;
	}

	@GetMapping
	@Operation(summary = "List all jobs, newest first",
			description = "Pages start at 0 and hold 20 jobs. With a level, only the posts that a student with that "
					+ "level can apply for are shown. Subject, marks, age, gender and state are not checked.")
	public AdminJobPageResponse getJobs(@RequestParam(required = false) JobStatus status,
			@Parameter(schema = @Schema(allowableValues = {"10TH", "12TH", "ITI", "DIPLOMA", "UG", "PG", "PHD"}))
			@RequestParam(required = false) String level,
			@RequestParam(defaultValue = "0") int page) {
		AdminParameters.checkPage(page);
		JobPage result = adminJobUseCase.list(status, AdminParameters.textToLevel(level), page);
		return AdminJobPageResponse.of(result);
	}

	@GetMapping("/{id}")
	@Operation(summary = "Get one job with all its posts", description = "Returns 404 if there is no such job.")
	public AdminJobResponse getJob(@PathVariable Long id) {
		return AdminJobResponse.of(adminJobUseCase.get(id));
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Create a job with its posts and rules",
			description = "Students see a PUBLISHED job at once, and never see a DRAFT. No alert is sent. Returns 409 "
					+ "if the organisation already has a job with this advertisement number.")
	public AdminJobResponse createJob(@AuthenticationPrincipal User user,
			@Valid @RequestBody SaveJobRequest request) {
		JobDetails job = adminJobUseCase.create(request.toCommand(user.getEmail(), null));
		return AdminJobResponse.of(job);
	}

	@PutMapping("/{id}")
	@Operation(summary = "Replace a job with its posts and rules",
			description = "Send the whole job. Students see the change at once. A PUBLISHED or CLOSED job cannot become "
					+ "a DRAFT again. Returns 409 if another job has this organisation and advertisement number.")
	public AdminJobResponse updateJob(@AuthenticationPrincipal User user, @PathVariable Long id,
			@Valid @RequestBody SaveJobRequest request) {
		JobDetails job = adminJobUseCase.update(request.toCommand(user.getEmail(), id));
		return AdminJobResponse.of(job);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Delete a job",
			description = "This cannot be undone. Returns 409 if a student has applied for the job or was sent an "
					+ "alert about it. Close the job instead.")
	public void deleteJob(@AuthenticationPrincipal User user, @PathVariable Long id) {
		adminJobUseCase.delete(id, user.getEmail());
	}
}
