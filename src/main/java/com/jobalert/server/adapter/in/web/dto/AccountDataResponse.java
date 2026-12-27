package com.jobalert.server.adapter.in.web.dto;

import com.jobalert.server.domain.model.AccountData;
import com.jobalert.server.domain.model.Consent;
import com.jobalert.server.domain.model.StudentJob;
import com.jobalert.server.domain.model.User;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Everything stored about the student. The profile is null if there is none. */
public record AccountDataResponse(String fullName, String email, String googleAccountId, String photoUrl,
		String accountStatus, Instant accountCreatedAt, ProfileResponse profile, List<ConsentRow> consents,
		List<AppliedJobRow> appliedJobs) {

	/** withdrawnAt is null while the consent is active. */
	public record ConsentRow(String purpose, String noticeVersion, Instant grantedAt, Instant withdrawnAt) {
	}

	public record AppliedJobRow(String organisation, String advtNo, String title, Instant appliedAt) {
	}

	public static AccountDataResponse of(AccountData data) {
		ProfileResponse profile = null;
		if (data.profile() != null) {
			profile = ProfileResponse.of(data.profile());
		}
		List<ConsentRow> consents = new ArrayList<>();
		for (Consent consent : data.consents()) {
			consents.add(new ConsentRow(consent.purpose().name(), consent.noticeVersion(), consent.grantedAt(),
					consent.withdrawnAt()));
		}
		List<AppliedJobRow> appliedJobs = new ArrayList<>();
		for (StudentJob row : data.appliedJobs()) {
			appliedJobs.add(new AppliedJobRow(row.job().organisation(), row.job().advtNo(), row.job().title(),
					row.appliedAt()));
		}
		User user = data.user();
		return new AccountDataResponse(user.getFullName(), user.getEmail(), user.getGoogleSub(), user.getPhotoUrl(),
				user.getStatus().name(), user.getCreatedAt(), profile, consents, appliedJobs);
	}
}
