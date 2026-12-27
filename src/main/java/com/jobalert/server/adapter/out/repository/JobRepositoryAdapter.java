package com.jobalert.server.adapter.out.repository;

import com.jobalert.server.adapter.out.repository.entity.JpaJobEntity;
import com.jobalert.server.adapter.out.repository.entity.JpaUserJobEntity;
import com.jobalert.server.adapter.out.repository.entity.UserJobId;
import com.jobalert.server.adapter.out.repository.mapper.JobEntityMapper;
import com.jobalert.server.domain.exception.JobAlreadyExistsException;
import com.jobalert.server.domain.exception.JobInUseException;
import com.jobalert.server.domain.exception.JobNotFoundException;
import com.jobalert.server.domain.model.Job;
import com.jobalert.server.domain.model.JobDetails;
import com.jobalert.server.domain.model.JobPage;
import com.jobalert.server.domain.model.JobStatus;
import com.jobalert.server.domain.model.QualificationLevel;
import com.jobalert.server.service.port.out.JobRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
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

	@Override
	public void saveApplied(Long userId, Long jobId, Instant appliedAt) {
		userJobs.save(new JpaUserJobEntity(new UserJobId(userId, jobId), appliedAt));
	}

	@Override
	public void deleteApplied(Long userId, Long jobId) {
		userJobs.deleteById(new UserJobId(userId, jobId));
	}

	@Override
	public void deleteAllApplied(Long userId) {
		userJobs.deleteByIdUserId(userId);
	}

	@Override
	public JobPage findPage(JobStatus status, List<QualificationLevel> levels, int page, int size) {
		Page<JpaJobEntity> result = jobs.findPage(status, levels.isEmpty(), levels, PageRequest.of(page, size));
		List<JobDetails> details = new ArrayList<>();
		for (JpaJobEntity row : result.getContent()) {
			details.add(mapper.toDetails(row));
		}
		return new JobPage(details, page, size, result.getTotalElements(), result.getTotalPages());
	}

	@Override
	public boolean exists(String organisation, String advtNo) {
		return jobs.existsByOrganisationIgnoreCaseAndAdvtNoIgnoreCase(organisation, advtNo);
	}

	@Override
	public boolean existsInAnotherJob(String organisation, String advtNo, Long jobId) {
		return jobs.existsByOrganisationIgnoreCaseAndAdvtNoIgnoreCaseAndIdNot(organisation, advtNo, jobId);
	}

	@Override
	public JobDetails create(JobDetails job, Long adminId) {
		return save(mapper.toNewEntity(job, adminId));
	}

	@Override
	public JobDetails update(JobDetails job) {
		JpaJobEntity row = jobs.findById(job.job().id()).orElseThrow(JobNotFoundException::new);
		row.replaceWith(mapper.toNewEntity(job, row.getCreatedBy()));
		return save(row);
	}

	@Override
	public void delete(Long jobId) {
		try {
			jobs.deleteById(jobId);
			// Sends the delete now, so that a refusal is caught here.
			jobs.flush();
		} catch (DataIntegrityViolationException e) {
			// The database refuses while user_jobs or campaigns rows point to the job.
			throw new JobInUseException();
		}
	}

	private JobDetails save(JpaJobEntity row) {
		try {
			return mapper.toDetails(jobs.saveAndFlush(row));
		} catch (DataIntegrityViolationException e) {
			// Two admins saved the same job at the same moment.
			String message = String.valueOf(e.getMostSpecificCause().getMessage()).toLowerCase();
			if (message.contains("uk_jobs_organisation_advt_no")) {
				throw new JobAlreadyExistsException();
			}
			throw e;
		}
	}

	private List<Job> toDomain(List<JpaJobEntity> rows) {
		List<Job> result = new ArrayList<>();
		for (JpaJobEntity row : rows) {
			result.add(mapper.toDomain(row));
		}
		return result;
	}
}
