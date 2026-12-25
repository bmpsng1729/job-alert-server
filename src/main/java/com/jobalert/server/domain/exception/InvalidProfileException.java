package com.jobalert.server.domain.exception;

/** The profile breaks a rule, such as the minimum age. The message says which one. */
public class InvalidProfileException extends RuntimeException {

	public InvalidProfileException(String message) {
		super(message);
	}
}
