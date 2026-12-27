package com.jobalert.server.domain.exception;

/** The signed-in user is not listed in ADMIN_EMAILS. */
public class NotAnAdminException extends RuntimeException {

	public NotAnAdminException() {
		super("Only admins can do this.");
	}
}
