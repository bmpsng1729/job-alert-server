package com.jobalert.server.service.port.out;

import com.jobalert.server.domain.model.Profile;
import java.util.Optional;

public interface ProfileRepository {

	Optional<Profile> findByUserId(Long userId);

	/** Saves the profile and replaces all qualifications of the student. */
	void save(Profile profile);
}
