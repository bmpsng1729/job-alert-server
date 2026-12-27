package com.jobalert.server.service.port.in;

import com.jobalert.server.domain.model.JobDetails;
import com.jobalert.server.domain.model.JobPage;
import com.jobalert.server.domain.model.JobStatus;
import com.jobalert.server.domain.model.QualificationLevel;
import com.jobalert.server.service.command.SaveJobCommand;

public interface AdminJobUseCase {

	/**
	 * Returns one page of all jobs, newest first. A null status or level means any.
	 * With a level, only the posts that a student with that level can apply for are returned.
	 */
	JobPage list(JobStatus status, QualificationLevel level, int page);

	/**
	 * Returns one job with all its posts.
	 *
	 * @throws com.jobalert.server.domain.exception.JobNotFoundException if there is no such job
	 */
	JobDetails get(Long jobId);

	/**
	 * Saves a new job with its posts and fees, and returns it with its IDs.
	 *
	 * @throws com.jobalert.server.domain.exception.InvalidJobException if the job breaks a rule
	 * @throws com.jobalert.server.domain.exception.JobAlreadyExistsException if the job was added before
	 */
	JobDetails create(SaveJobCommand command);

	/**
	 * Replaces everything in a saved job, including its posts and fees.
	 *
	 * @throws com.jobalert.server.domain.exception.JobNotFoundException if there is no such job
	 * @throws com.jobalert.server.domain.exception.InvalidJobException if the job breaks a rule
	 * @throws com.jobalert.server.domain.exception.JobAlreadyExistsException if another job has the same
	 *         organisation and advertisement number
	 */
	JobDetails update(SaveJobCommand command);

	/**
	 * Deletes a job with its posts and fees.
	 *
	 * @throws com.jobalert.server.domain.exception.JobNotFoundException if there is no such job
	 * @throws com.jobalert.server.domain.exception.JobInUseException if a student applied for it or was sent it
	 */
	void delete(Long jobId, String adminEmail);
}
