package com.jobalert.server.adapter.in.web;

import com.jobalert.server.adapter.in.web.dto.AdminStudentPageResponse;
import com.jobalert.server.domain.model.Category;
import com.jobalert.server.domain.model.Gender;
import com.jobalert.server.domain.model.StudentFilter;
import com.jobalert.server.domain.model.StudentPage;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.port.in.AdminStudentUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/students")
@Tag(name = "Admin: students", description = "Only for admins. Every view is recorded in the audit log.")
public class AdminStudentController {

	private final AdminStudentUseCase adminStudentUseCase;

	public AdminStudentController(AdminStudentUseCase adminStudentUseCase) {
		this.adminStudentUseCase = adminStudentUseCase;
	}

	@GetMapping
	@Operation(summary = "List students, newest first",
			description = "Pages start at 0 and hold 20 students. level is the highest completed qualification. "
					+ "Students without a profile, or who withdrew consent to use it, are left out.")
	public AdminStudentPageResponse getStudents(@AuthenticationPrincipal User user,
			@Parameter(schema = @Schema(allowableValues = {"10TH", "12TH", "ITI", "DIPLOMA", "UG", "PG", "PHD"}))
			@RequestParam(required = false) String level,
			@Parameter(description = "Two capital letters, such as JH")
			@RequestParam(required = false) String stateCode,
			@RequestParam(required = false) Category category,
			@RequestParam(required = false) Gender gender,
			@RequestParam(defaultValue = "0") int page) {
		AdminParameters.checkPage(page);
		// An empty value in the URL means any, as it does for the other filters.
		String state = stateCode;
		if (state != null && state.isEmpty()) {
			state = null;
		}
		StudentFilter filter = new StudentFilter(AdminParameters.textToLevel(level), state, category, gender);
		StudentPage result = adminStudentUseCase.list(user.getEmail(), filter, page);
		return AdminStudentPageResponse.of(result);
	}
}
