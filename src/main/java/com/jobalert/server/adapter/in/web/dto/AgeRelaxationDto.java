package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.AgeRelaxation;
import com.jobalert.server.domain.model.AgeRelaxationGroup;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Extra years on the maximum age for one group. */
public record AgeRelaxationDto(
		@NotNull(message = "appliesTo is required")
		@Pattern(regexp = "OBC_NCL|SC|ST|PWBD|EX_SERVICEMAN",
				message = "appliesTo must be OBC_NCL, SC, ST, PWBD or EX_SERVICEMAN")
		String appliesTo,

		@NotNull(message = "extraYears is required")
		@Min(value = 1, message = "extraYears must be between 1 and 50")
		@Max(value = 50, message = "extraYears must be between 1 and 50")
		Integer extraYears) {

	public static AgeRelaxationDto of(AgeRelaxation relaxation) {
		return new AgeRelaxationDto(relaxation.appliesTo().name(), relaxation.extraYears());
	}

	public AgeRelaxation toDomain() {
		return new AgeRelaxation(AgeRelaxationGroup.valueOf(appliesTo), extraYears);
	}
}
