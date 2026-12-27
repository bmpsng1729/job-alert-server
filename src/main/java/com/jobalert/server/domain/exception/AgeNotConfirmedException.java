package com.jobalert.server.domain.exception;

/** A new student did not confirm that they are 18 or older, so nothing about them may be saved. */
public class AgeNotConfirmedException extends RuntimeException {

	public AgeNotConfirmedException() {
		super("Confirm that you are 18 or older before you sign in.");
	}
}
