package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.Student;
import com.jobalert.server.domain.model.StudentPage;
import java.util.ArrayList;
import java.util.List;

/** One page of students. The totals count every page. */
public record AdminStudentPageResponse(List<AdminStudentResponse> students, int page, int size, long totalStudents,
		int totalPages) {

	public static AdminStudentPageResponse of(StudentPage page) {
		List<AdminStudentResponse> students = new ArrayList<>();
		for (Student student : page.students()) {
			students.add(AdminStudentResponse.of(student));
		}
		return new AdminStudentPageResponse(students, page.page(), page.size(), page.totalStudents(),
				page.totalPages());
	}
}
