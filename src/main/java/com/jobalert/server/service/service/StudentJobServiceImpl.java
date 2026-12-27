package com.jobalert.server.service.service;

import com.jobalert.server.domain.exception.JobNotFoundException;
import com.jobalert.server.domain.model.Consent;
import com.jobalert.server.domain.model.ConsentPurpose;
import com.jobalert.server.domain.model.EligiblePost;
import com.jobalert.server.domain.model.Job;
import com.jobalert.server.domain.model.JobCounts;
import com.jobalert.server.domain.model.JobDetails;
import com.jobalert.server.domain.model.JobPost;
import com.jobalert.server.domain.model.JobSort;
import com.jobalert.server.domain.model.JobStatus;
import com.jobalert.server.domain.model.JobView;
import com.jobalert.server.domain.model.Profile;
import com.jobalert.server.domain.model.StudentJob;
import com.jobalert.server.domain.model.StudentJobDetails;
import com.jobalert.server.domain.model.StudentJobPage;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.domain.model.UserStatus;
import com.jobalert.server.domain.policy.EligibilityPolicy;
import com.jobalert.server.domain.policy.FeePolicy;
import com.jobalert.server.service.port.in.StudentJobUseCase;
import com.jobalert.server.service.port.out.ConsentRepository;
import com.jobalert.server.service.port.out.JobRepository;
import com.jobalert.server.service.port.out.ProfileRepository;
import com.jobalert.server.service.port.out.UserRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class StudentJobServiceImpl implements StudentJobUseCase {

	private static final int PAGE_SIZE = 20;
	private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");

	private final JobRepository jobRepository;
	private final ProfileRepository profileRepository;
	private final ConsentRepository consentRepository;
	private final UserRepository userRepository;

	StudentJobServiceImpl(JobRepository jobRepository, ProfileRepository profileRepository,
			ConsentRepository consentRepository, UserRepository userRepository) {
		this.jobRepository = jobRepository;
		this.profileRepository = profileRepository;
		this.consentRepository = consentRepository;
		this.userRepository = userRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public StudentJobPage list(Long userId, JobView view, JobSort sort, int page) {
		// Step 1: find the student's jobs. All three lists are needed for the counts.
		Optional<Profile> profile = findUsableProfile(userId);
		Map<Long, Instant> appliedTimes = jobRepository.findAppliedTimes(userId);
		LocalDate today = LocalDate.now(INDIA);
		List<StudentJob> todo = findNotApplied(jobRepository.findOpen(today), profile, appliedTimes);
		List<StudentJob> missed = findNotApplied(jobRepository.findPastLastDate(today), profile, appliedTimes);
		List<StudentJob> applied = findApplied(profile, appliedTimes);
		JobCounts counts = new JobCounts(todo.size(), applied.size(), missed.size());

		// Step 2: sort the lists and pick the one that was asked for.
		sortJobs(todo, sort);
		sortJobs(applied, sort);
		sortJobs(missed, sort);
		List<StudentJob> jobs = new ArrayList<>();
		if (view == JobView.TODO || view == JobView.ALL) {
			jobs.addAll(todo);
		}
		if (view == JobView.APPLIED || view == JobView.ALL) {
			jobs.addAll(applied);
		}
		if (view == JobView.MISSED) {
			jobs.addAll(missed);
		}

		// Step 3: cut out the page.
		return cutPage(jobs, page, counts);
	}

	@Override
	@Transactional(readOnly = true)
	public StudentJobDetails getDetails(Long userId, Long jobId) {
		// Step 1: find the job. Students never see drafts.
		JobDetails details = jobRepository.findDetails(jobId).orElseThrow(JobNotFoundException::new);
		Job job = details.job();
		if (job.status() == JobStatus.DRAFT) {
			throw new JobNotFoundException();
		}

		// Step 2: check that the job belongs to this student, by the same rules as the lists.
		Optional<Profile> profile = findUsableProfile(userId);
		Instant appliedAt = jobRepository.findAppliedTimes(userId).get(jobId);
		List<JobPost> matchingPosts = findEligiblePosts(profile, job);
		if (appliedAt == null && matchingPosts.isEmpty()) {
			throw new JobNotFoundException();
		}

		// Step 3: explain why each post matches, and find the student's fee.
		List<EligiblePost> eligiblePosts = new ArrayList<>();
		for (JobPost post : matchingPosts) {
			eligiblePosts.add(EligibilityPolicy.explain(profile.get(), post));
		}
		Integer fee = null;
		if (profile.isPresent()) {
			fee = FeePolicy.findFee(profile.get(), details.fees());
		}

		return new StudentJobDetails(details, appliedAt, isClosed(job), fee, eligiblePosts);
	}

	@Override
	@Transactional
	public void markApplied(Long userId, Long jobId) {
		// Throws JobNotFoundException if the student may not see this job.
		StudentJobDetails job = getDetails(userId, jobId);
		if (job.appliedAt() == null) {
			jobRepository.saveApplied(userId, jobId, Instant.now());
		}
	}

	@Override
	@Transactional
	public void unmarkApplied(Long userId, Long jobId) {
		jobRepository.deleteApplied(userId, jobId);
	}

	private void sortJobs(List<StudentJob> jobs, JobSort sort) {
		if (sort == JobSort.SALARY) {
			jobs.sort(this::compareBySalary);
		} else {
			jobs.sort(this::compareByLastDate);
		}
	}

	private boolean isClosed(Job job) {
		if (job.status() == JobStatus.CLOSED) {
			return true;
		}
		return job.applyEnd() != null && job.applyEnd().isBefore(LocalDate.now(INDIA));
	}

	/** Returns nothing if the student may not be matched with jobs. */
	private Optional<Profile> findUsableProfile(Long userId) {
		User user = userRepository.findById(userId).orElseThrow();
		if (user.getStatus() != UserStatus.ACTIVE || !hasProfileConsent(userId)) {
			return Optional.empty();
		}
		return profileRepository.findByUserId(userId);
	}

	private boolean hasProfileConsent(Long userId) {
		for (Consent consent : consentRepository.findActiveByUserId(userId)) {
			if (consent.purpose() == ConsentPurpose.PROFILE) {
				return true;
			}
		}
		return false;
	}

	/** Keeps a job even if the student no longer matches it, because they did apply. */
	private List<StudentJob> findApplied(Optional<Profile> profile, Map<Long, Instant> appliedTimes) {
		List<StudentJob> result = new ArrayList<>();
		for (Job job : jobRepository.findByIds(appliedTimes.keySet())) {
			if (job.status() != JobStatus.DRAFT) {
				List<JobPost> eligiblePosts = findEligiblePosts(profile, job);
				result.add(new StudentJob(job, appliedTimes.get(job.id()), eligiblePosts));
			}
		}
		return result;
	}

	/** Keeps the jobs that match the student and that they have not applied for. */
	private List<StudentJob> findNotApplied(List<Job> jobs, Optional<Profile> profile,
			Map<Long, Instant> appliedTimes) {
		List<StudentJob> result = new ArrayList<>();
		for (Job job : jobs) {
			boolean applied = appliedTimes.containsKey(job.id());
			List<JobPost> eligiblePosts = findEligiblePosts(profile, job);
			if (!applied && !eligiblePosts.isEmpty()) {
				result.add(new StudentJob(job, null, eligiblePosts));
			}
		}
		return result;
	}

	private List<JobPost> findEligiblePosts(Optional<Profile> profile, Job job) {
		List<JobPost> eligiblePosts = new ArrayList<>();
		if (profile.isEmpty()) {
			return eligiblePosts;
		}
		for (JobPost post : job.posts()) {
			if (EligibilityPolicy.isEligible(profile.get(), post)) {
				eligiblePosts.add(post);
			}
		}
		return eligiblePosts;
	}

	/** Soonest last date first. Jobs with no last date go last. */
	private int compareByLastDate(StudentJob a, StudentJob b) {
		LocalDate dateA = a.job().applyEnd();
		LocalDate dateB = b.job().applyEnd();
		if (dateA == null && dateB != null) {
			return 1;
		}
		if (dateA != null && dateB == null) {
			return -1;
		}
		if (dateA != null && !dateA.equals(dateB)) {
			return dateA.compareTo(dateB);
		}
		// Same date: use the ID, so the order is the same on every page.
		return a.job().id().compareTo(b.job().id());
	}

	/** Highest starting pay first. Jobs with no stated pay go last. */
	private int compareBySalary(StudentJob a, StudentJob b) {
		Integer payA = a.startingPay();
		Integer payB = b.startingPay();
		if (payA == null && payB != null) {
			return 1;
		}
		if (payA != null && payB == null) {
			return -1;
		}
		if (payA != null && !payA.equals(payB)) {
			return payB.compareTo(payA);
		}
		return compareByLastDate(a, b);
	}

	private StudentJobPage cutPage(List<StudentJob> jobs, int page, JobCounts counts) {
		int totalJobs = jobs.size();
		int totalPages = totalJobs / PAGE_SIZE;
		if (totalJobs % PAGE_SIZE > 0) {
			totalPages = totalPages + 1;
		}

		List<StudentJob> jobsOnPage = List.of();
		if (page < totalPages) {
			int start = page * PAGE_SIZE;
			int end = Math.min(start + PAGE_SIZE, totalJobs);
			jobsOnPage = jobs.subList(start, end);
		}
		return new StudentJobPage(jobsOnPage, page, PAGE_SIZE, totalJobs, totalPages, counts);
	}
}
