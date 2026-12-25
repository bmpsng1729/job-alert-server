package com.jobalert.server.service.port.in;

import com.jobalert.server.domain.model.JobSort;
import com.jobalert.server.domain.model.JobView;
import com.jobalert.server.domain.model.StudentJobPage;

public interface StudentJobUseCase {

	/**
	 * Returns one page of the student's jobs. Pages start at 0, and a page after the last one is empty.
	 * To do and missed are empty until the account is active and the profile consent is given.
	 */
	StudentJobPage list(Long userId, JobView view, JobSort sort, int page);
}
