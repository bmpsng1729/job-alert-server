package com.jobalert.server.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Every field is required, so a forgotten field cannot give or withdraw consent by accident. */
public record UpdateConsentsRequest(
		@NotBlank(message = "noticeVersion is required")
		@Size(max = 20, message = "noticeVersion must be at most 20 characters")
		String noticeVersion,

		@NotNull(message = "profile must be true or false")
		Boolean profile,

		@NotNull(message = "emailAlerts must be true or false")
		Boolean emailAlerts,

		@NotNull(message = "whatsappAlerts must be true or false")
		Boolean whatsappAlerts) {
}
