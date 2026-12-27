package com.jobalert.server.service.service;

import com.jobalert.server.domain.exception.InvalidJobException;
import com.jobalert.server.domain.exception.JobAlreadyExistsException;
import com.jobalert.server.domain.exception.JobNotFoundException;
import com.jobalert.server.domain.exception.NotAnAdminException;
import com.jobalert.server.domain.model.Admin;
import com.jobalert.server.domain.model.AgeRelaxation;
import com.jobalert.server.domain.model.AgeRelaxationGroup;
import com.jobalert.server.domain.model.AuditAction;
import com.jobalert.server.domain.model.Job;
import com.jobalert.server.domain.model.JobDetails;
import com.jobalert.server.domain.model.JobFee;
import com.jobalert.server.domain.model.JobPage;
import com.jobalert.server.domain.model.JobPost;
import com.jobalert.server.domain.model.JobStatus;
import com.jobalert.server.domain.model.PostQualification;
import com.jobalert.server.domain.model.QualificationLevel;
import com.jobalert.server.domain.policy.QualificationPolicy;
import com.jobalert.server.service.command.SaveJobCommand;
import com.jobalert.server.service.port.in.AdminJobUseCase;
import com.jobalert.server.service.port.out.AdminRepository;
import com.jobalert.server.service.port.out.AuditLogRepository;
import com.jobalert.server.service.port.out.JobRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class AdminJobServiceImpl implements AdminJobUseCase {

	private static final int PAGE_SIZE = 20;

	private final JobRepository jobRepository;
	private final AdminRepository adminRepository;
	private final AuditLogRepository auditLogRepository;

	AdminJobServiceImpl(JobRepository jobRepository, AdminRepository adminRepository,
			AuditLogRepository auditLogRepository) {
		this.jobRepository = jobRepository;
		this.adminRepository = adminRepository;
		this.auditLogRepository = auditLogRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public JobPage list(JobStatus status, QualificationLevel level, int page) {
		if (level == null) {
			return jobRepository.findPage(status, List.of(), page, PAGE_SIZE);
		}

		// Step 1: find the jobs with at least one post for this level.
		List<QualificationLevel> levels = QualificationPolicy.findUsableLevels(level);
		JobPage result = jobRepository.findPage(status, levels, page, PAGE_SIZE);

		// Step 2: leave out the other posts of those jobs.
		List<JobDetails> jobs = new ArrayList<>();
		for (JobDetails details : result.jobs()) {
			jobs.add(keepPostsForLevels(details, levels));
		}
		return new JobPage(jobs, result.page(), result.size(), result.totalJobs(), result.totalPages());
	}

	@Override
	@Transactional(readOnly = true)
	public JobDetails get(Long jobId) {
		return jobRepository.findDetails(jobId).orElseThrow(JobNotFoundException::new);
	}

	@Override
	@Transactional
	public JobDetails create(SaveJobCommand command) {
		Admin admin = findAdmin(command.adminEmail());

		// Step 1: check the job.
		JobDetails details = command.job();
		Job job = details.job();
		if (job.status() == JobStatus.CLOSED) {
			throw new InvalidJobException("A new job must be a draft or published.");
		}
		checkJob(details);
		if (jobRepository.exists(job.organisation(), job.advtNo())) {
			throw new JobAlreadyExistsException();
		}

		// Step 2: save it, and record who added it.
		JobDetails saved = jobRepository.create(details, admin.id());
		auditLogRepository.save(admin.id(), AuditAction.CREATE_JOB, "jobs", saved.job().id());
		return saved;
	}

	@Override
	@Transactional
	public JobDetails update(SaveJobCommand command) {
		Admin admin = findAdmin(command.adminEmail());

		// Step 1: check the new details.
		JobDetails details = command.job();
		Job job = details.job();
		JobStatus oldStatus = get(job.id()).job().status();
		if (job.status() == JobStatus.DRAFT && oldStatus != JobStatus.DRAFT) {
			// Students may have seen it already, and a draft would disappear from their lists.
			throw new InvalidJobException("A published job cannot become a draft again. Close it instead.");
		}
		checkJob(details);
		if (jobRepository.existsInAnotherJob(job.organisation(), job.advtNo(), job.id())) {
			throw new JobAlreadyExistsException();
		}

		// Step 2: save them, and record who changed the job.
		JobDetails saved = jobRepository.update(details);
		auditLogRepository.save(admin.id(), AuditAction.UPDATE_JOB, "jobs", job.id());
		return saved;
	}

	@Override
	@Transactional
	public void delete(Long jobId, String adminEmail) {
		Admin admin = findAdmin(adminEmail);
		// Throws JobNotFoundException if there is no such job.
		get(jobId);
		jobRepository.delete(jobId);
		auditLogRepository.save(admin.id(), AuditAction.DELETE_JOB, "jobs", jobId);
	}

	private Admin findAdmin(String email) {
		return adminRepository.findByEmail(email).orElseThrow(NotAnAdminException::new);
	}

	private JobDetails keepPostsForLevels(JobDetails details, List<QualificationLevel> levels) {
		Job job = details.job();
		List<JobPost> posts = new ArrayList<>();
		for (JobPost post : job.posts()) {
			if (needsOneOf(post, levels)) {
				posts.add(post);
			}
		}
		Job smallerJob = new Job(job.id(), job.organisation(), job.advtNo(), job.title(), job.applyStart(),
				job.applyEnd(), job.examDate(), job.officialUrl(), job.status(), posts);
		return new JobDetails(smallerJob, details.notificationPdfUrl(), details.howToApply(),
				details.documentsRequired(), details.fees());
	}

	private boolean needsOneOf(JobPost post, List<QualificationLevel> levels) {
		for (PostQualification qualification : post.qualifications()) {
			if (levels.contains(qualification.level())) {
				return true;
			}
		}
		return false;
	}

	private void checkJob(JobDetails details) {
		Job job = details.job();
		if (job.applyStart() != null && job.applyEnd() != null && job.applyEnd().isBefore(job.applyStart())) {
			throw new InvalidJobException("The last date to apply cannot be before the first date.");
		}
		for (JobPost post : job.posts()) {
			checkPost(post);
		}
		checkFees(details.fees());
	}

	private void checkPost(JobPost post) {
		String name = post.postName();
		if (post.minAge() != null && post.maxAge() != null && post.maxAge() < post.minAge()) {
			throw new InvalidJobException(name + ": the maximum age cannot be below the minimum age.");
		}
		boolean hasAgeLimit = post.minAge() != null || post.maxAge() != null;
		if (hasAgeLimit && post.ageAsOn() == null) {
			throw new InvalidJobException(name + ": enter the date on which the age is counted.");
		}
		if (post.salaryMin() != null && post.salaryMax() != null && post.salaryMax() < post.salaryMin()) {
			throw new InvalidJobException(name + ": the maximum pay cannot be below the minimum pay.");
		}

		// Each group can have only one relaxation.
		Set<AgeRelaxationGroup> groups = new HashSet<>();
		for (AgeRelaxation relaxation : post.ageRelaxations()) {
			boolean isNew = groups.add(relaxation.appliesTo());
			if (!isNew) {
				throw new InvalidJobException(name + ": add only one age relaxation for " + relaxation.appliesTo() + ".");
			}
		}
	}

	/** Each category and gender can have only one fee. */
	private void checkFees(List<JobFee> fees) {
		Set<String> groups = new HashSet<>();
		for (JobFee fee : fees) {
			boolean isNew = groups.add(fee.category() + " " + fee.gender());
			if (!isNew) {
				throw new InvalidJobException("Add only one fee for each category and gender.");
			}
		}
	}
}
