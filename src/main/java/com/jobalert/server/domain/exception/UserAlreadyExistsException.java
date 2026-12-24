package com.jobalert.server.domain.exception;

/** Another user is already stored for the same Google account. */
public class UserAlreadyExistsException extends RuntimeException {

	public UserAlreadyExistsException(Throwable cause) {
		super("A user already exists for this Google account.", cause);

}
}
