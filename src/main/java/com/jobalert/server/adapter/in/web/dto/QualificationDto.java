package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.Qualification;
import com.jobalert.server.domain.model.QualificationLevel;
import com.jobalert.server.domain.model.QualificationStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** One qualification, used in both the request and the response. */
public record QualificationDto(
		@NotNull(message = "level is required")
		@Pattern(regexp = "10TH|12TH|ITI|DIPLOMA|UG|PG|PHD",
				message = "level must be 10TH, 12TH, ITI, DIPLOMA, UG, PG or PHD")
		String level,

		@Size(max = 150, message = "discipline must be at most 150 characters")
		String discipline,

		@Size(max = 255, message = "institution must be at most 255 characters")
		String institution,

		@Min(value = 1940, message = "passingYear must be between 1940 and 2100")
		@Max(value = 2100, message = "passingYear must be between 1940 and 2100")
		Integer passingYear,

		@DecimalMin(value = "0", message = "percentage must be between 0 and 100")
		@DecimalMax(value = "100", message = "percentage must be between 0 and 100")
		@Digits(integer = 3, fraction = 2, message = "percentage can have at most 2 decimal places")
		BigDecimal percentage,

		@NotNull(message = "status is required")
		@Pattern(regexp = "PURSUING|COMPLETED", message = "status must be PURSUING or COMPLETED")
		String status) {

	public static QualificationDto of(Qualification qualification) {
		return new QualificationDto(levelToText(qualification.level()), qualification.discipline(),
				qualification.institution(), qualification.passingYear(), qualification.percentage(),
				qualification.status().name());
	}

	public Qualification toDomain() {
		return new Qualification(textToLevel(level), emptyToNull(discipline), emptyToNull(institution), passingYear,
				percentage, QualificationStatus.valueOf(status));
	}

	/** Java names cannot start with a digit, so 10TH and 12TH need their own names. */
	static String levelToText(QualificationLevel level) {
		if (level == QualificationLevel.TENTH) {
			return "10TH";
		}
		if (level == QualificationLevel.TWELFTH) {
			return "12TH";
		}
		return level.name();
	}

	/** Throws IllegalArgumentException if there is no such level. */
	public static QualificationLevel textToLevel(String text) {
		if (text.equals("10TH")) {
			return QualificationLevel.TENTH;
		}
		if (text.equals("12TH")) {
			return QualificationLevel.TWELFTH;
		}
		return QualificationLevel.valueOf(text);
	}

	/** An empty form field means "not given". */
	static String emptyToNull(String text) {
		if (text == null || text.isBlank()) {
			return null;
		}
		return text.strip();
	}
}
