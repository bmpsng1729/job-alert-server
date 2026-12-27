package com.jobalert.server.service.service;

import com.jobalert.server.domain.exception.AccountBlockedException;
import com.jobalert.server.domain.exception.AgeNotConfirmedException;
import com.jobalert.server.domain.exception.UserAlreadyExistsException;
import com.jobalert.server.domain.model.Admin;
import com.jobalert.server.domain.model.GoogleAccount;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.command.GoogleSignInCommand;
import com.jobalert.server.service.port.in.AuthUseCase;
import com.jobalert.server.service.port.out.AdminRepository;
import com.jobalert.server.service.port.out.GoogleTokenPort;
import com.jobalert.server.service.port.out.UserRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Not @Transactional: after a failed insert, the lookup in {@link #create} needs a fresh transaction. */
@Service
class AuthServiceImpl implements AuthUseCase {

	private final GoogleTokenPort google;
	private final UserRepository users;
	private final AdminRepository admins;

	AuthServiceImpl(GoogleTokenPort google, UserRepository users, AdminRepository admins) {
		this.google = google;
		this.users = users;
		this.admins = admins;
	}

	@Override
	public User signInWithGoogle(GoogleSignInCommand command) {
		GoogleAccount account = google.verify(command.idToken());
		Optional<User> existing = users.findByGoogleSub(account.sub());
		User user;
		if (existing.isPresent()) {
			user = refresh(existing.get(), account);
		} else if (command.adultConfirmed()) {
			user = create(account);
		} else {
			// Do not save anything about someone who may be a child.
			throw new AgeNotConfirmedException();
		}
		if (user.isBlocked()) {
			throw new AccountBlockedException();
		}
		return user;
	}

	@Override
	public Optional<Admin> findAdmin(User user) {
		return admins.findByEmail(user.getEmail());
	}

	private User refresh(User user, GoogleAccount account) {
		user.updateFromGoogle(account.email(), account.name(), account.photoUrl());
		return users.save(user);
	}

	private User create(GoogleAccount account) {
		try {
			return users.save(User.register(account.sub(), account.email(), account.name(), account.photoUrl()));
		} catch (UserAlreadyExistsException e) {
			// Two first sign-ins at the same moment: the other one created the user.
			return users.findByGoogleSub(account.sub()).orElseThrow(() -> e);
		}
	}
}
