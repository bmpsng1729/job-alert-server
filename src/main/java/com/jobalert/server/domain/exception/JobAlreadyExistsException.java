package com.jobalert.server.domain.exception;

/** The organisation already has a job with this advertisement number. */
public class JobAlreadyExistsException extends RuntimeException {

	public JobAlreadyExistsException() {
		super("This organisation already has a job with this advertisement number.");
	}
}
