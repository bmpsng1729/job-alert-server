package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.Profile;
import com.jobalert.server.domain.model.Qualification;
import com.jobalert.server.domain.model.Student;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.domain.policy.QualificationPolicy;
import java.util.ArrayList;
import java.util.List;

/**
 * One student in the admin list. It leaves out details the list does not need, such as the date of birth.
 * highestQualifications can hold more than one, such as 12th and ITI.
 */
public record AdminStudentResponse(Long id, String fullName, String email, String status, String gender,
		String category, String stateCode, String district, List<QualificationDto> highestQualifications) {

	public static AdminStudentResponse of(Student student) {
		User user = student.user();
		Profile profile = student.profile();
		List<QualificationDto> qualifications = new ArrayList<>();
		for (Qualification qualification : QualificationPolicy.findHighest(profile.qualifications())) {
			qualifications.add(QualificationDto.of(qualification));
		}
		return new AdminStudentResponse(user.getId(), user.getFullName(), user.getEmail(), user.getStatus().name(),
				profile.gender().name(), profile.category().name(), profile.stateCode(), profile.district(),
				qualifications);
	}
}
