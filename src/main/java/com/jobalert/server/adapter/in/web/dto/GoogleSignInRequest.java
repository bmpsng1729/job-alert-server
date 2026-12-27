package com.jobalert.server.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;

/** adultConfirmed may be left out. It then counts as false, which is fine for an existing account. */
public record GoogleSignInRequest(
		@NotBlank(message = "credential is required") String credential,
		Boolean adultConfirmed) {
}
