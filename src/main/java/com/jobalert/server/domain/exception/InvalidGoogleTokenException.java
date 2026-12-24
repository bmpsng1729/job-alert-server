package com.jobalert.server.domain.exception;

/** The Google token is forged, expired or meant for another app. */
public class InvalidGoogleTokenException extends RuntimeException {

	public InvalidGoogleTokenException(Throwable cause) {
		super("Google sign-in could not be verified. Please try again.", cause);

}
}
