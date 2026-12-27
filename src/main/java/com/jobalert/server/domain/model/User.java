package com.jobalert.server.domain.model;

import java.time.Instant;

/** A student account. */
public class User {

	private final Long id;
	private final String googleSub;
	private String email;
	private String fullName;
	private String photoUrl;
	private final String phoneE164;
	private final Instant phoneVerifiedAt;
	private UserStatus status;
	private final Instant createdAt;

	/** Rebuilds a user that is already stored. Use {@link #register} for a new one. */
	public User(Long id, String googleSub, String email, String fullName, String photoUrl, String phoneE164,
			Instant phoneVerifiedAt, UserStatus status, Instant createdAt) {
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

	/** A new user has no ID until it is saved. */
	public static User register(String googleSub, String email, String fullName, String photoUrl) {
		return new User(null, googleSub, email, fullName, photoUrl, null, null, UserStatus.ONBOARDING,
				Instant.now());
	}

	public void updateFromGoogle(String email, String fullName, String photoUrl) {
		this.email = email;
		this.fullName = fullName;
		this.photoUrl = photoUrl;
	}

	/** The profile is finished. An active or blocked account stays as it is. */
	public void finishOnboarding() {
		if (status == UserStatus.ONBOARDING) {
			status = UserStatus.ACTIVE;
		}
	}

	/** The profile was removed, so an active account must fill it in again. */
	public void restartOnboarding() {
		if (status == UserStatus.ACTIVE) {
			status = UserStatus.ONBOARDING;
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

	/** The address of the Google photo, or null if there is none. */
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
