package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.Profile;
import com.jobalert.server.domain.model.Qualification;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Has the same fields as the request. Before the first save every field is null and the list is empty. */
public record ProfileResponse(LocalDate dob, String gender, String category, String stateCode, String district,
		Boolean pwbd, Boolean exServiceman, List<QualificationDto> qualifications, Instant updatedAt) {

	public static ProfileResponse empty() {
		return new ProfileResponse(null, null, null, null, null, null, null, List.of(), null);
	}

	public static ProfileResponse of(Profile profile) {
		List<QualificationDto> qualificationList = new ArrayList<>();
		for (Qualification qualification : profile.qualifications()) {
			qualificationList.add(QualificationDto.of(qualification));
		}
		return new ProfileResponse(profile.dob(), profile.gender().name(), profile.category().name(),
				profile.stateCode(), profile.district(), profile.pwbd(), profile.exServiceman(), qualificationList,
				profile.updatedAt());
	}
}
