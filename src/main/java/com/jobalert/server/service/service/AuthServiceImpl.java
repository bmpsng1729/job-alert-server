package com.jobalert.server.service.service;

import com.jobalert.server.domain.exception.AccountBlockedException;
import com.jobalert.server.domain.exception.UserAlreadyExistsException;
import com.jobalert.server.domain.model.GoogleAccount;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.command.GoogleSignInCommand;
import com.jobalert.server.service.port.in.AuthUseCase;
import com.jobalert.server.service.port.out.GoogleTokenPort;
import com.jobalert.server.service.port.out.UserRepository;
import org.springframework.stereotype.Service;

/** Not @Transactional: after a failed insert, the lookup in {@link #create} needs a fresh transaction. */
@Service
class AuthServiceImpl implements AuthUseCase {

	private final GoogleTokenPort google;
	private final UserRepository users;

	AuthServiceImpl(GoogleTokenPort google, UserRepository users) {
		this.google = google;
		this.users = users;
	}

	@Override
	public User signInWithGoogle(GoogleSignInCommand command) {
		GoogleAccount account = google.verify(command.idToken());
		User user = users.findByGoogleSub(account.sub())
				.map(existing -> refresh(existing, account))
				.orElseGet(() -> create(account));
		if (user.isBlocked()) {
			throw new AccountBlockedException();
		}
		return user;
	}

	private User refresh(User user, GoogleAccount account) {
		user.updateFromGoogle(account.email(), account.name());
		return users.save(user);
	}

	private User create(GoogleAccount account) {
		try {
			return users.save(User.register(account.sub(), account.email(), account.name()));
		} catch (UserAlreadyExistsException e) {
			// Two first sign-ins at the same moment: the other one created the user.
			return users.findByGoogleSub(account.sub()).orElseThrow(() -> e);
		}
	}
}
