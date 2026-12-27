package com.jobalert.server.service.port.out;

import com.jobalert.server.domain.model.Job;
import com.jobalert.server.domain.model.JobDetails;
import com.jobalert.server.domain.model.JobPage;
import com.jobalert.server.domain.model.JobStatus;
import com.jobalert.server.domain.model.QualificationLevel;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface JobRepository {

	/** Returns published jobs whose last date is today, later or not stated. */
	List<Job> findOpen(LocalDate today);

	/** Returns published and closed jobs whose last date is before today. */
	List<Job> findPastLastDate(LocalDate today);

	List<Job> findByIds(Collection<Long> ids);

	Optional<JobDetails> findDetails(Long jobId);

	/** Returns when the student applied, by job ID. Holds only the jobs they applied for. */
	Map<Long, Instant> findAppliedTimes(Long userId);

	void saveApplied(Long userId, Long jobId, Instant appliedAt);

	/** Does nothing if the student had not applied for the job. */
	void deleteApplied(Long userId, Long jobId);

	void deleteAllApplied(Long userId);

	/**
	 * Returns one page of all jobs, newest first. A null status means any. If levels is not empty, only jobs
	 * with a post that asks for one of those levels are returned.
	 */
	JobPage findPage(JobStatus status, List<QualificationLevel> levels, int page, int size);

	boolean exists(String organisation, String advtNo);

	/** Like exists, but does not count the job with this ID. */
	boolean existsInAnotherJob(String organisation, String advtNo, Long jobId);

	/**
	 * Saves a new job with its posts and fees, and returns it with its IDs.
	 *
	 * @throws com.jobalert.server.domain.exception.JobAlreadyExistsException if the organisation already has a job
	 *         with this advertisement number
	 */
	JobDetails create(JobDetails job, Long adminId);

	/**
	 * Replaces everything in a saved job. Its posts get new IDs.
	 *
	 * @throws com.jobalert.server.domain.exception.JobNotFoundException if there is no such job
	 * @throws com.jobalert.server.domain.exception.JobAlreadyExistsException if another job has the same
	 *         organisation and advertisement number
	 */
	JobDetails update(JobDetails job);

	/**
	 * Deletes a job with its posts and fees.
	 *
	 * @throws com.jobalert.server.domain.exception.JobInUseException if an application or alert points to it
	 */
	void delete(Long jobId);
}
