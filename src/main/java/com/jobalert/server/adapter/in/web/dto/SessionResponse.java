package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.User;

public record SessionResponse(UserResponse user) {

	public static SessionResponse of(User user) {
		return new SessionResponse(
				new UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getStatus()));
	}
}
