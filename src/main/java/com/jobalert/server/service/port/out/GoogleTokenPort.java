package com.jobalert.server.service.port.out;

import com.jobalert.server.domain.model.GoogleAccount;

public interface GoogleTokenPort {

	/**
	 * @throws com.jobalert.server.domain.exception.InvalidGoogleTokenException if the token is not valid for this app
	 * @throws com.jobalert.server.domain.exception.GoogleUnavailableException if the token could not be checked
	 */
	GoogleAccount verify(String idToken);
}
