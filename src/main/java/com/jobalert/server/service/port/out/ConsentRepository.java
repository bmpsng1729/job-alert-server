package com.jobalert.server.service.port.out;

import com.jobalert.server.domain.model.Consent;
import java.util.List;

public interface ConsentRepository {

	/** Returns the consents that are not withdrawn, oldest first. */
	List<Consent> findActiveByUserId(Long userId);

	/** Returns all consents, also the withdrawn ones, oldest first. */
	List<Consent> findAllByUserId(Long userId);

	/** Returns the stored consent, which has an ID. */
	Consent save(Consent consent);
}
