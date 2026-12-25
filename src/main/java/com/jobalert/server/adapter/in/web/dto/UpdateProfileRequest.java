package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.Category;
import com.jobalert.server.domain.model.Gender;
import com.jobalert.server.domain.model.Qualification;
import com.jobalert.server.service.command.UpdateProfileCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** The whole profile. The qualifications replace the ones saved before. */
public record UpdateProfileRequest(
		@NotNull(message = "dob is required")
		LocalDate dob,

		@NotNull(message = "gender is required")
		@Pattern(regexp = "MALE|FEMALE|TRANSGENDER", message = "gender must be MALE, FEMALE or TRANSGENDER")
		String gender,

		@NotNull(message = "category is required")
		@Pattern(regexp = "GEN|EWS|OBC_NCL|OBC_CL|SC|ST",
				message = "category must be GEN, EWS, OBC_NCL, OBC_CL, SC or ST")
		String category,

		@NotNull(message = "stateCode is required")
		@Pattern(regexp = "[A-Z]{2}", message = "stateCode must be two capital letters, such as JH")
		String stateCode,

		@NotBlank(message = "district is required")
		@Size(max = 100, message = "district must be at most 100 characters")
		String district,

		@NotNull(message = "pwbd must be true or false")
		Boolean pwbd,

		@NotNull(message = "exServiceman must be true or false")
		Boolean exServiceman,

		@NotEmpty(message = "Add at least one qualification")
		@Size(max = 20, message = "Add at most 20 qualifications")
		List<@NotNull(message = "A qualification cannot be null") @Valid QualificationDto> qualifications) {

	public UpdateProfileCommand toCommand(Long userId) {
		List<Qualification> qualificationList = new ArrayList<>();
		for (QualificationDto qualification : qualifications) {
			qualificationList.add(qualification.toDomain());
		}
		return new UpdateProfileCommand(userId, dob, Gender.valueOf(gender), Category.valueOf(category), stateCode,
				district.strip(), pwbd, exServiceman, qualificationList);
	}
}
