package com.jobalert.server.domain.exception;

/** The job cannot be deleted, because applications or alerts point to it. */
public class JobInUseException extends RuntimeException {

	public JobInUseException() {
		super("This job cannot be deleted, because students have applied for it or were sent an alert. "
				+ "Edit it and close it instead.");
	}
}
