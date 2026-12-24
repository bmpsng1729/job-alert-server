package com.jobalert.server.domain.exception;

/** Google's public keys could not be loaded, so the token was not judged. */
public class GoogleUnavailableException extends RuntimeException {

	public GoogleUnavailableException(Throwable cause) {
		super("Could not reach Google. Please try again shortly.", cause);

}
}
