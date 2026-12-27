package com.jobalert.server.adapter.out.repository.mapper;

import com.jobalert.server.adapter.out.repository.entity.JpaUserEntity;
import com.jobalert.server.domain.model.User;
import org.springframework.stereotype.Component;

/** Copies every field both ways, because saving writes the whole row. */
@Component
public class UserEntityMapper {

	public JpaUserEntity toEntity(User user) {
		return new JpaUserEntity(user.getId(), user.getGoogleSub(), user.getEmail(), user.getFullName(),
				user.getPhotoUrl(), user.getPhoneE164(), user.getPhoneVerifiedAt(), user.getStatus(), user.getCreatedAt());
	}

	public User toDomain(JpaUserEntity entity) {
		return new User(entity.getId(), entity.getGoogleSub(), entity.getEmail(), entity.getFullName(),
				entity.getPhotoUrl(), entity.getPhoneE164(), entity.getPhoneVerifiedAt(), entity.getStatus(),
				entity.getCreatedAt());
	}
}
