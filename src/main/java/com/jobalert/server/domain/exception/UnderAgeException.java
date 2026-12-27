package com.jobalert.server.domain.exception;

/** The date of birth shows that the student is under 18. */
public class UnderAgeException extends RuntimeException {

	public UnderAgeException(String message) {
		super(message);
	}
}
