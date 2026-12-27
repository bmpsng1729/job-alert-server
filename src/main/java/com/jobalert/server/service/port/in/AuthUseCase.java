package com.jobalert.server.service.port.in;

import com.jobalert.server.domain.model.Admin;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.command.GoogleSignInCommand;
import java.util.Optional;

public interface AuthUseCase {

	/**
	 * Creates the user on first sign-in, and refreshes the name and email after that.
	 *
	 * @throws com.jobalert.server.domain.exception.AgeNotConfirmedException if a new user did not confirm that
	 *         they are 18 or older. Nothing is saved then.
	 */
	User signInWithGoogle(GoogleSignInCommand command);

	/** Returns nothing if the user is not an admin. */
	Optional<Admin> findAdmin(User user);
}
