package com.jobalert.server.service.service;

import com.jobalert.server.domain.model.Consent;
import com.jobalert.server.domain.model.ConsentPurpose;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.command.UpdateConsentsCommand;
import com.jobalert.server.service.port.in.ConsentUseCase;
import com.jobalert.server.service.port.out.ConsentRepository;
import com.jobalert.server.service.port.out.JobRepository;
import com.jobalert.server.service.port.out.ProfileRepository;
import com.jobalert.server.service.port.out.UserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ConsentServiceImpl implements ConsentUseCase {

	private final ConsentRepository consentRepository;
	private final ProfileRepository profileRepository;
	private final JobRepository jobRepository;
	private final UserRepository userRepository;

	ConsentServiceImpl(ConsentRepository consentRepository, ProfileRepository profileRepository,
			JobRepository jobRepository, UserRepository userRepository) {
		this.consentRepository = consentRepository;
		this.profileRepository = profileRepository;
		this.jobRepository = jobRepository;
		this.userRepository = userRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public List<Consent> getActive(Long userId) {
		return consentRepository.findActiveByUserId(userId);
	}

	@Override
	@Transactional
	public List<Consent> update(UpdateConsentsCommand command) {
		Long userId = command.userId();
		String noticeVersion = command.noticeVersion();

		// Lock the user first, so a profile save at the same moment waits.
		User user = userRepository.findByIdForUpdate(userId).orElseThrow();

		updateOne(userId, noticeVersion, ConsentPurpose.PROFILE, command.profile());
		updateOne(userId, noticeVersion, ConsentPurpose.EMAIL_ALERTS, command.emailAlerts());
		updateOne(userId, noticeVersion, ConsentPurpose.WHATSAPP_ALERTS, command.whatsappAlerts());

		// Without consent there is no reason to keep the profile.
		if (!command.profile()) {
			profileRepository.delete(userId);
			jobRepository.deleteAllApplied(userId);
			user.restartOnboarding();
			userRepository.save(user);
		}

		return consentRepository.findActiveByUserId(userId);
	}

	/** Gives or withdraws consent for one purpose. */
	private void updateOne(Long userId, String noticeVersion, ConsentPurpose purpose, boolean agreed) {
		boolean alreadySaved = false;

		// Step 1: look at the consents the student has now.
		for (Consent consent : consentRepository.findActiveByUserId(userId)) {
			if (consent.purpose() == purpose) {
				boolean sameNotice = consent.noticeVersion().equals(noticeVersion);
				if (agreed && sameNotice) {
					// The student agreed to this before, so keep it.
					alreadySaved = true;
				} else {
					// The student said no, or agreed to a different notice, so close the old one.
					consentRepository.save(consent.withdraw());
				}
			}
		}

		// Step 2: save a new consent if the student agreed and it is not saved yet.
		if (agreed && !alreadySaved) {
			consentRepository.save(Consent.grant(userId, purpose, noticeVersion));
		}
	}
}
