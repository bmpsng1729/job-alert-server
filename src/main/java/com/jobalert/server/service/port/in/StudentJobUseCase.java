package com.jobalert.server.service.port.in;

import com.jobalert.server.domain.model.JobSort;
import com.jobalert.server.domain.model.JobView;
import com.jobalert.server.domain.model.StudentJobDetails;
import com.jobalert.server.domain.model.StudentJobPage;

public interface StudentJobUseCase {

	/**
	 * Returns one page of the student's jobs. Pages start at 0, and a page after the last one is empty.
	 * To do and missed are empty until the account is active and the profile consent is given.
	 */
	StudentJobPage list(Long userId, JobView view, JobSort sort, int page);

	/**
	 * Returns one job in full. Throws JobNotFoundException if the job does not exist, is a draft, or neither
	 * matches the student nor was applied for by them.
	 */
	StudentJobDetails getDetails(Long userId, Long jobId);

	/**
	 * Records that the student applied. Doing it again keeps the first time. It also works after the last date,
	 * because the student may have applied in time. Throws JobNotFoundException in the same cases as getDetails.
	 */
	void markApplied(Long userId, Long jobId);

	/** Undoes markApplied. Does nothing if the job was not marked. */
	void unmarkApplied(Long userId, Long jobId);
}
