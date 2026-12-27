package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.AdminRole;
import com.jobalert.server.domain.model.UserStatus;

/** photoUrl is null if Google sent no photo. adminRole is null for everyone who is not an admin. */
public record UserResponse(Long id, String email, String fullName, String photoUrl, UserStatus status,
		AdminRole adminRole) {
}
