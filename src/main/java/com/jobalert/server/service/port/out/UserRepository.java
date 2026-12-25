package com.jobalert.server.service.port.out;

import com.jobalert.server.domain.model.User;
import java.util.Optional;

public interface UserRepository {

	Optional<User> findById(Long id);

	/** Also locks the user until the transaction ends, so other changes to the same user wait. */
	Optional<User> findByIdForUpdate(Long id);

	Optional<User> findByGoogleSub(String googleSub);

	/**
	 * Returns the stored user, which has an ID.
	 *
	 * @throws com.jobalert.server.domain.exception.UserAlreadyExistsException if a new user's Google account is taken
	 */
	User save(User user);
}
