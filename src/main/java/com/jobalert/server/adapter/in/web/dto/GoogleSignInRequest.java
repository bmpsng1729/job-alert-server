package com.jobalert.server.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;

public record GoogleSignInRequest(@NotBlank(message = "credential is required") String credential) {
}
