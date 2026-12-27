package com.jobalert.server.service.service;

import com.jobalert.server.domain.exception.InvalidProfileException;
import com.jobalert.server.domain.exception.ProfileConsentMissingException;
import com.jobalert.server.domain.exception.UnderAgeException;
import com.jobalert.server.domain.model.Consent;
import com.jobalert.server.domain.model.ConsentPurpose;
import com.jobalert.server.domain.model.Profile;
import com.jobalert.server.domain.model.Qualification;
import com.jobalert.server.domain.model.QualificationStatus;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.domain.model.UserStatus;
import com.jobalert.server.service.command.UpdateProfileCommand;
import com.jobalert.server.service.port.in.ProfileUseCase;
import com.jobalert.server.service.port.out.ConsentRepository;
import com.jobalert.server.service.port.out.ProfileRepository;
import com.jobalert.server.service.port.out.UserRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ProfileServiceImpl implements ProfileUseCase {

	private static final int MIN_AGE = 18;
	private static final int MAX_AGE = 100;
	private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");

	private final ProfileRepository profileRepository;
	private final ConsentRepository consentRepository;
	private final UserRepository userRepository;

	ProfileServiceImpl(ProfileRepository profileRepository, ConsentRepository consentRepository,
			UserRepository userRepository) {
		this.profileRepository = profileRepository;
		this.consentRepository = consentRepository;
		this.userRepository = userRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Profile> get(Long userId) {
		return profileRepository.findByUserId(userId);
	}

	/** noRollbackFor: the account of a student under 18 must stay deleted. */
	@Override
	@Transactional(noRollbackFor = UnderAgeException.class)
	public Profile update(UpdateProfileCommand command) {
		Long userId = command.userId();

		// Step 1: lock the user first, so two saves at the same moment run one after the other.
		User user = userRepository.findByIdForUpdate(userId).orElseThrow();

		// Step 2: check that the profile may be saved.
		if (!hasProfileConsent(userId)) {
			throw new ProfileConsentMissingException();
		}
		LocalDate today = LocalDate.now(INDIA);
		checkAge(user, command.dob(), today);
		checkPassingYears(command, today);

		// Step 3: save the profile. The database stores microseconds.
		Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
		Profile profile = new Profile(userId, command.dob(), command.gender(), command.category(),
				command.stateCode(), command.district(), command.pwbd(), command.exServiceman(),
				command.qualifications(), now);
		profileRepository.save(profile);

		// Step 4: the profile is finished, so a new account becomes active.
		user.finishOnboarding();
		userRepository.save(user);

		return profile;
	}

	private boolean hasProfileConsent(Long userId) {
		for (Consent consent : consentRepository.findActiveByUserId(userId)) {
			if (consent.purpose() == ConsentPurpose.PROFILE) {
				return true;
			}
		}
		return false;
	}

	private void checkAge(User user, LocalDate dob, LocalDate today) {
		int age = Period.between(dob, today).getYears();
		if (age < MIN_AGE) {
			String message = "You must be " + MIN_AGE + " or older to use this service.";
			if (user.getStatus() == UserStatus.ONBOARDING) {
				// We now know that this person is under 18, so keep nothing about them.
				userRepository.delete(user.getId());
				message = message + " Your account has been deleted.";
			}
			throw new UnderAgeException(message);
		}
		if (age > MAX_AGE) {
			throw new InvalidProfileException("Check the date of birth.");
		}
	}

	private void checkPassingYears(UpdateProfileCommand command, LocalDate today) {
		for (Qualification qualification : command.qualifications()) {
			boolean completed = qualification.status() == QualificationStatus.COMPLETED;
			Integer passingYear = qualification.passingYear();
			if (completed && passingYear != null && passingYear > today.getYear()) {
				throw new InvalidProfileException("A completed qualification cannot have a passing year in the future.");
			}
		}
	}
}
