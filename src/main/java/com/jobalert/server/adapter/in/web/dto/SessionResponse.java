package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.Admin;
import com.jobalert.server.domain.model.AdminRole;
import com.jobalert.server.domain.model.User;
import java.util.Optional;

public record SessionResponse(UserResponse user) {

	public static SessionResponse of(User user, Optional<Admin> admin) {
		AdminRole adminRole = null;
		if (admin.isPresent()) {
			adminRole = admin.get().role();
		}
		return new SessionResponse(new UserResponse(user.getId(), user.getEmail(), user.getFullName(),
				user.getPhotoUrl(), user.getStatus(), adminRole));
	}
}
