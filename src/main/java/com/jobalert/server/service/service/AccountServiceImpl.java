package com.jobalert.server.service.service;

import com.jobalert.server.domain.model.AccountData;
import com.jobalert.server.domain.model.Consent;
import com.jobalert.server.domain.model.Job;
import com.jobalert.server.domain.model.Profile;
import com.jobalert.server.domain.model.StudentJob;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.port.in.AccountUseCase;
import com.jobalert.server.service.port.out.ConsentRepository;
import com.jobalert.server.service.port.out.JobRepository;
import com.jobalert.server.service.port.out.ProfileRepository;
import com.jobalert.server.service.port.out.UserRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class AccountServiceImpl implements AccountUseCase {

	private final UserRepository userRepository;
	private final ProfileRepository profileRepository;
	private final ConsentRepository consentRepository;
	private final JobRepository jobRepository;

	AccountServiceImpl(UserRepository userRepository, ProfileRepository profileRepository,
			ConsentRepository consentRepository, JobRepository jobRepository) {
		this.userRepository = userRepository;
		this.profileRepository = profileRepository;
		this.consentRepository = consentRepository;
		this.jobRepository = jobRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public AccountData getData(Long userId) {
		User user = userRepository.findById(userId).orElseThrow();
		Profile profile = profileRepository.findByUserId(userId).orElse(null);
		List<Consent> consents = consentRepository.findAllByUserId(userId);

		Map<Long, Instant> appliedTimes = jobRepository.findAppliedTimes(userId);
		List<StudentJob> appliedJobs = new ArrayList<>();
		for (Job job : jobRepository.findByIds(appliedTimes.keySet())) {
			appliedJobs.add(new StudentJob(job, appliedTimes.get(job.id()), List.of()));
		}
		return new AccountData(user, profile, consents, appliedJobs);
	}

	@Override
	@Transactional
	public void delete(Long userId) {
		// The database also deletes every row that points to the user.
		userRepository.delete(userId);
	}
}
