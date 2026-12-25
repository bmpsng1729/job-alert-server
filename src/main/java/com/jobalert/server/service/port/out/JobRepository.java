package com.jobalert.server.service.port.out;

import com.jobalert.server.domain.model.Job;
import com.jobalert.server.domain.model.JobDetails;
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
}
