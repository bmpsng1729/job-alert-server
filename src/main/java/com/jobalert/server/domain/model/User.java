package com.jobalert.server.domain.model;

import java.time.Instant;

/** A student account. */
public class User {

	private final Long id;
	private final String googleSub;
	private String email;
	private String fullName;
	private final String phoneE164;
	private final Instant phoneVerifiedAt;
	private UserStatus status;
	private final Instant createdAt;

	/** Rebuilds a user that is already stored. Use {@link #register} for a new one. */
	public User(Long id, String googleSub, String email, String fullName, String phoneE164, Instant phoneVerifiedAt,
			UserStatus status, Instant createdAt) {
		this.id = id;
		this.googleSub = googleSub;
		this.email = email;
		this.fullName = fullName;
		this.phoneE164 = phoneE164;
		this.phoneVerifiedAt = phoneVerifiedAt;
		this.status = status;
		this.createdAt = createdAt;
	}

	/** A new user has no ID until it is saved. */
	public static User register(String googleSub, String email, String fullName) {
		return new User(null, googleSub, email, fullName, null, null, UserStatus.ONBOARDING, Instant.now());
	}

	public void updateFromGoogle(String email, String fullName) {
		this.email = email;
		this.fullName = fullName;
	}

	/** The profile is finished. An active or blocked account stays as it is. */
	public void finishOnboarding() {
		if (status == UserStatus.ONBOARDING) {
			status = UserStatus.ACTIVE;
		}
	}

	public void block() {
		status = UserStatus.BLOCKED;
	}

	public boolean isBlocked() {
		return status == UserStatus.BLOCKED;
	}

	public Long getId() {
		return id;
	}

	/** Google's permanent ID for the account. Emails can change, this does not. */
	public String getGoogleSub() {
		return googleSub;
	}

	public String getEmail() {
		return email;
	}

	public String getFullName() {
		return fullName;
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
