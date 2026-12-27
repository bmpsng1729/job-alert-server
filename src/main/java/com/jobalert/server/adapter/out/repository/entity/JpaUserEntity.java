package com.jobalert.server.adapter.out.repository.entity;

import com.jobalert.server.domain.model.User;
import com.jobalert.server.domain.model.UserStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A row of the users table. The rest of the app uses {@link User}. */
@Entity
@Table(name = "users")
public class JpaUserEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, updatable = false)
	private String googleSub;

	@Column(nullable = false)
	private String email;

	private String fullName;

	@Column(length = 1000)
	private String photoUrl;

	@Column(name = "phone_e164")
	private String phoneE164;

	private Instant phoneVerifiedAt;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false)
	private UserStatus status;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	protected JpaUserEntity() {
	}

	public JpaUserEntity(Long id, String googleSub, String email, String fullName, String photoUrl,
			String phoneE164, Instant phoneVerifiedAt, UserStatus status, Instant createdAt) {
		this.id = id;
		this.googleSub = googleSub;
		this.email = email;
		this.fullName = fullName;
		this.photoUrl = photoUrl;
		this.phoneE164 = phoneE164;
		this.phoneVerifiedAt = phoneVerifiedAt;
		this.status = status;
		this.createdAt = createdAt;
	}

	public Long getId() {
		return id;
	}

	public String getGoogleSub() {
		return googleSub;
	}

	public String getEmail() {
		return email;
	}

	public String getFullName() {
		return fullName;
	}

	public String getPhotoUrl() {
		return photoUrl;
	}

	public String getPhoneE164() {
		return phoneE164;
	}

	public Instant getPhoneVerifiedAt() {
		return phoneVerifiedAt;
	}

	public UserStatus getStatus() {
		return status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
