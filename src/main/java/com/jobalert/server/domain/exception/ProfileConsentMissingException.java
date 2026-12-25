package com.jobalert.server.domain.exception;

/** The student has not agreed to their profile being stored and used. */
public class ProfileConsentMissingException extends RuntimeException {

	public ProfileConsentMissingException() {
		super("Agree to the use of your profile before saving it.");
	}
}
