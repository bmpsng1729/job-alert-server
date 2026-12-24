package com.jobalert.server.service.port.in;

import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.command.GoogleSignInCommand;

public interface AuthUseCase {

	/** Creates the user on first sign-in, and refreshes the name and email after that. */
	User signInWithGoogle(GoogleSignInCommand command);
}
