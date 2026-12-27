package com.jobalert.server.domain.exception;

/** The job breaks a rule, such as a last date before the first date. The message says which one. */
public class InvalidJobException extends RuntimeException {

	public InvalidJobException(String message) {
		super(message);
	}
}
