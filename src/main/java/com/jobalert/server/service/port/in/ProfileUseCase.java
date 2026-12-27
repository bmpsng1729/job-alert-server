package com.jobalert.server.service.port.in;

import com.jobalert.server.domain.model.Profile;
import com.jobalert.server.service.command.UpdateProfileCommand;
import java.util.Optional;

public interface ProfileUseCase {

	/** Returns nothing if the student has not saved a profile yet. */
	Optional<Profile> get(Long userId);

	/**
	 * Saves the profile, replaces all qualifications and makes a new account active.
	 *
	 * @throws com.jobalert.server.domain.exception.ProfileConsentMissingException if the student has not agreed to it
	 * @throws com.jobalert.server.domain.exception.UnderAgeException if the student is under 18. An account that
	 *         has no profile yet is deleted then.
	 * @throws com.jobalert.server.domain.exception.InvalidProfileException if the profile breaks a rule
	 */
	Profile update(UpdateProfileCommand command);
}
