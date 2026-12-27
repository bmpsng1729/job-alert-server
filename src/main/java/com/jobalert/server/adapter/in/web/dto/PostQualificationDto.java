package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.PostQualification;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** A qualification that a post accepts. No discipline means any subject. */
public record PostQualificationDto(
		@NotNull(message = "level is required")
		@Pattern(regexp = "10TH|12TH|ITI|DIPLOMA|UG|PG|PHD",
				message = "level must be 10TH, 12TH, ITI, DIPLOMA, UG, PG or PHD")
		String level,

		@Size(max = 150, message = "discipline must be at most 150 characters")
		String discipline,

		@DecimalMin(value = "0", message = "minPercentage must be between 0 and 100")
		@DecimalMax(value = "100", message = "minPercentage must be between 0 and 100")
		@Digits(integer = 3, fraction = 2, message = "minPercentage can have at most 2 decimal places")
		BigDecimal minPercentage) {

	public static PostQualificationDto of(PostQualification qualification) {
		return new PostQualificationDto(QualificationDto.levelToText(qualification.level()),
				qualification.discipline(), qualification.minPercentage());
	}

	public PostQualification toDomain() {
		return new PostQualification(QualificationDto.textToLevel(level), QualificationDto.emptyToNull(discipline),
				minPercentage);
	}
}
