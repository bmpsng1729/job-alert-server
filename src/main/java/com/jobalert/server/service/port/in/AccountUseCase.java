package com.jobalert.server.service.port.in;

import com.jobalert.server.domain.model.AccountData;

public interface AccountUseCase {

	/** Returns everything stored about the student, for them to read or download. */
	AccountData getData(Long userId);

	/** Deletes the student with their profile, qualifications, consents and applied marks. */
	void delete(Long userId);
}
