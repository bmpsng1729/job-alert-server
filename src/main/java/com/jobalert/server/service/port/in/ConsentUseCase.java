package com.jobalert.server.service.port.in;

import com.jobalert.server.domain.model.Consent;
import com.jobalert.server.service.command.UpdateConsentsCommand;
import java.util.List;

public interface ConsentUseCase {

	/** Returns the consents that are active now, oldest first. */
	List<Consent> getActive(Long userId);

	/**
	 * Gives and withdraws consent to match the command, and returns the active consents.
	 * Without the profile consent, the saved profile and applied marks are deleted.
	 * Agreeing again to a different notice version is recorded as a new consent.
	 */
	List<Consent> update(UpdateConsentsCommand command);
}
