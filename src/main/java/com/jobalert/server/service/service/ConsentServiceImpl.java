package com.jobalert.server.service.service;

import com.jobalert.server.domain.model.Consent;
import com.jobalert.server.domain.model.ConsentPurpose;
import com.jobalert.server.service.command.UpdateConsentsCommand;
import com.jobalert.server.service.port.in.ConsentUseCase;
import com.jobalert.server.service.port.out.ConsentRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ConsentServiceImpl implements ConsentUseCase {

	private final ConsentRepository consentRepository;

	ConsentServiceImpl(ConsentRepository consentRepository) {
		this.consentRepository = consentRepository;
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

		updateOne(userId, noticeVersion, ConsentPurpose.PROFILE, command.profile());
		updateOne(userId, noticeVersion, ConsentPurpose.EMAIL_ALERTS, command.emailAlerts());
		updateOne(userId, noticeVersion, ConsentPurpose.WHATSAPP_ALERTS, command.whatsappAlerts());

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
