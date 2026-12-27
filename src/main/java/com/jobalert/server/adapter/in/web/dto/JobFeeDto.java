package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.FeeCategory;
import com.jobalert.server.domain.model.FeeGender;
import com.jobalert.server.domain.model.JobFee;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** The fee in rupees for one group. ANY means every category or gender. */
public record JobFeeDto(
		@NotNull(message = "category is required for a fee")
		@Pattern(regexp = "ANY|GEN|EWS|OBC_NCL|OBC_CL|SC|ST",
				message = "category must be ANY, GEN, EWS, OBC_NCL, OBC_CL, SC or ST")
		String category,

		@NotNull(message = "gender is required for a fee")
		@Pattern(regexp = "ANY|MALE|FEMALE|TRANSGENDER", message = "gender must be ANY, MALE, FEMALE or TRANSGENDER")
		String gender,

		@NotNull(message = "amount is required for a fee")
		@Min(value = 0, message = "amount must be 0 or more")
		Integer amount) {

	public static JobFeeDto of(JobFee fee) {
		return new JobFeeDto(fee.category().name(), fee.gender().name(), fee.amount());
	}

	public JobFee toDomain() {
		return new JobFee(FeeCategory.valueOf(category), FeeGender.valueOf(gender), amount);
	}
}
