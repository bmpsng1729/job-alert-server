package com.jobalert.server.adapter.in.web;

import com.jobalert.server.adapter.in.web.dto.StudentJobDetailsResponse;
import com.jobalert.server.adapter.in.web.dto.StudentJobPageResponse;
import com.jobalert.server.domain.model.JobSort;
import com.jobalert.server.domain.model.JobView;
import com.jobalert.server.domain.model.StudentJobDetails;
import com.jobalert.server.domain.model.StudentJobPage;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.port.in.StudentJobUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/me/jobs")
@Tag(name = "My jobs", description = "Jobs that match the signed-in student.")
public class StudentJobController {

	private final StudentJobUseCase studentJobUseCase;

	public StudentJobController(StudentJobUseCase studentJobUseCase) {
		this.studentJobUseCase = studentJobUseCase;
	}

	@GetMapping
	@Operation(summary = "List the student's jobs",
			description = "Pages start at 0 and hold 20 jobs. todo and missed list only jobs with a post the student "
					+ "is eligible for, and are empty until the profile is saved and its consent is given.")
	public StudentJobPageResponse getJobs(@AuthenticationPrincipal User user,
			@Parameter(schema = @Schema(allowableValues = {"todo", "applied", "missed"}, defaultValue = "todo"))
			@RequestParam(defaultValue = "todo") String view,
			@Parameter(schema = @Schema(allowableValues = {"last_date", "salary"}, defaultValue = "last_date"))
			@RequestParam(defaultValue = "last_date") String sort,
			@RequestParam(defaultValue = "0") int page) {
		if (page < 0) {
			throw badRequest("page must be 0 or more");
		}
		StudentJobPage result = studentJobUseCase.list(user.getId(), textToView(view), textToSort(sort), page);
		return StudentJobPageResponse.of(result);
	}

	@GetMapping("/{id}")
	@Operation(summary = "Job details, with checks and fee",
			description = "checks shows why the student is eligible for each post. Returns 404 for a job that neither "
					+ "matches the student nor was applied for by them.")
	public StudentJobDetailsResponse getJob(@AuthenticationPrincipal User user, @PathVariable Long id) {
		StudentJobDetails result = studentJobUseCase.getDetails(user.getId(), id);
		return StudentJobDetailsResponse.of(result);
	}

	private static JobView textToView(String text) {
		return switch (text) {
			case "todo" -> JobView.TODO;
			case "applied" -> JobView.APPLIED;
			case "missed" -> JobView.MISSED;
			default -> throw badRequest("view must be todo, applied or missed");
		};
	}

	private static JobSort textToSort(String text) {
		return switch (text) {
			case "last_date" -> JobSort.LAST_DATE;
			case "salary" -> JobSort.SALARY;
			default -> throw badRequest("sort must be last_date or salary");
		};
	}

	private static ResponseStatusException badRequest(String message) {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
	}
}
