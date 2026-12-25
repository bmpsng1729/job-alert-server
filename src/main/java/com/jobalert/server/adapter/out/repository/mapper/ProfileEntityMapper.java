package com.jobalert.server.adapter.out.repository.mapper;

import com.jobalert.server.adapter.out.repository.entity.JpaUserProfileEntity;
import com.jobalert.server.adapter.out.repository.entity.JpaUserQualificationEntity;
import com.jobalert.server.domain.model.Profile;
import com.jobalert.server.domain.model.Qualification;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/** A profile is one user_profiles row and several user_qualifications rows. */
@Component
public class ProfileEntityMapper {

	public JpaUserProfileEntity toEntity(Profile profile) {
		return new JpaUserProfileEntity(profile.userId(), profile.dob(), profile.gender(), profile.category(),
				profile.stateCode(), profile.district(), profile.pwbd(), profile.exServiceman(), profile.updatedAt());
	}

	/** Always a new row, so it has no ID yet. */
	public JpaUserQualificationEntity toEntity(Long userId, Qualification qualification) {
		return new JpaUserQualificationEntity(null, userId, qualification.level(), qualification.discipline(),
				qualification.institution(), qualification.passingYear(), qualification.percentage(),
				qualification.status());
	}

	public Profile toDomain(JpaUserProfileEntity profile, List<JpaUserQualificationEntity> rows) {
		List<Qualification> qualifications = new ArrayList<>();
		for (JpaUserQualificationEntity row : rows) {
			qualifications.add(new Qualification(row.getLevel(), row.getDiscipline(), row.getInstitution(),
					row.getPassingYear(), row.getPercentage(), row.getStatus()));
		}
		return new Profile(profile.getUserId(), profile.getDob(), profile.getGender(), profile.getCategory(),
				profile.getStateCode(), profile.getDistrict(), profile.isPwbd(), profile.isExServiceman(),
				qualifications, profile.getUpdatedAt());
	}
}
