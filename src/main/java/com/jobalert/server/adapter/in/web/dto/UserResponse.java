package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.UserStatus;

public record UserResponse(Long id, String email, String fullName, UserStatus status) {
}
