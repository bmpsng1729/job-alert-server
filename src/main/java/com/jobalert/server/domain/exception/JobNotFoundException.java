package com.jobalert.server.domain.exception;

/** The job does not exist, or this student may not see it. */
public class JobNotFoundException extends RuntimeException {

	public JobNotFoundException() {
		super("Job not found");
	}
}
