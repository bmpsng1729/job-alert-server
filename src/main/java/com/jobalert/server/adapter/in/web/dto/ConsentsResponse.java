package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.Consent;
import com.jobalert.server.domain.model.ConsentPurpose;
import java.util.List;

public record ConsentsResponse(ConsentChoice profile, ConsentChoice emailAlerts, ConsentChoice whatsappAlerts) {

	public static ConsentsResponse of(List<Consent> activeConsents) {
		ConsentChoice profile = findChoice(activeConsents, ConsentPurpose.PROFILE);
		ConsentChoice emailAlerts = findChoice(activeConsents, ConsentPurpose.EMAIL_ALERTS);
		ConsentChoice whatsappAlerts = findChoice(activeConsents, ConsentPurpose.WHATSAPP_ALERTS);
		return new ConsentsResponse(profile, emailAlerts, whatsappAlerts);
	}

	private static ConsentChoice findChoice(List<Consent> activeConsents, ConsentPurpose purpose) {
		for (Consent consent : activeConsents) {
			if (consent.purpose() == purpose) {
				return new ConsentChoice(true, consent.noticeVersion(), consent.grantedAt());
			}
		}
		// No active consent was found, so the answer is "not granted".
		return new ConsentChoice(false, null, null);
	}
}
