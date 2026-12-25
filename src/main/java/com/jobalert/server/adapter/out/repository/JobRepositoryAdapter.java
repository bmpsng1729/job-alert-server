package com.jobalert.server.adapter.out.repository;

import com.jobalert.server.adapter.out.repository.entity.JpaJobEntity;
import com.jobalert.server.adapter.out.repository.entity.JpaUserJobEntity;
import com.jobalert.server.adapter.out.repository.mapper.JobEntityMapper;
import com.jobalert.server.domain.model.Job;
import com.jobalert.server.domain.model.JobDetails;
import com.jobalert.server.service.port.out.JobRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Posts are loaded while mapping, so call this inside a transaction. */
@Component
class JobRepositoryAdapter implements JobRepository {

	private final JobJpaRepository jobs;
	private final UserJobJpaRepository userJobs;
	private final JobEntityMapper mapper;

	JobRepositoryAdapter(JobJpaRepository jobs, UserJobJpaRepository userJobs, JobEntityMapper mapper) {
		this.jobs = jobs;
		this.userJobs = userJobs;
		this.mapper = mapper;
	}

	@Override
	public List<Job> findOpen(LocalDate today) {
		return toDomain(jobs.findOpen(today));
	}

	@Override
	public List<Job> findPastLastDate(LocalDate today) {
		return toDomain(jobs.findPastLastDate(today));
	}

	@Override
	public List<Job> findByIds(Collection<Long> ids) {
		return toDomain(jobs.findAllById(ids));
	}

	@Override
	public Optional<JobDetails> findDetails(Long jobId) {
		return jobs.findById(jobId).map(mapper::toDetails);
	}

	@Override
	public Map<Long, Instant> findAppliedTimes(Long userId) {
		Map<Long, Instant> appliedTimes = new HashMap<>();
		for (JpaUserJobEntity row : userJobs.findByIdUserId(userId)) {
			appliedTimes.put(row.getId().jobId(), row.getAppliedAt());
		}
		return appliedTimes;
	}

	private List<Job> toDomain(List<JpaJobEntity> rows) {
		List<Job> result = new ArrayList<>();
		for (JpaJobEntity row : rows) {
			result.add(mapper.toDomain(row));
		}
		return result;
	}
}
