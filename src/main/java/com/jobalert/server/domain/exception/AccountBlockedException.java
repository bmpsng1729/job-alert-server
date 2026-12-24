package com.jobalert.server.domain.exception;

/** An admin has blocked this account. */
public class AccountBlockedException extends RuntimeException {

	public AccountBlockedException() {
		super("This account is blocked.");

}
}
