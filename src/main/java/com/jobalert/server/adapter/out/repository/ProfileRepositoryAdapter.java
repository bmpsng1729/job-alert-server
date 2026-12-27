package com.jobalert.server.adapter.out.repository;

import com.jobalert.server.adapter.out.repository.entity.JpaUserProfileEntity;
import com.jobalert.server.adapter.out.repository.entity.JpaUserQualificationEntity;
import com.jobalert.server.adapter.out.repository.mapper.ProfileEntityMapper;
import com.jobalert.server.domain.model.Profile;
import com.jobalert.server.domain.model.Qualification;
import com.jobalert.server.service.port.out.ProfileRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
class ProfileRepositoryAdapter implements ProfileRepository {

	private final ProfileJpaRepository profiles;
	private final QualificationJpaRepository qualifications;
	private final ProfileEntityMapper mapper;

	ProfileRepositoryAdapter(ProfileJpaRepository profiles, QualificationJpaRepository qualifications,
			ProfileEntityMapper mapper) {
		this.profiles = profiles;
		this.qualifications = qualifications;
		this.mapper = mapper;
	}

	@Override
	public Optional<Profile> findByUserId(Long userId) {
		Optional<JpaUserProfileEntity> profile = profiles.findById(userId);
		if (profile.isEmpty()) {
			return Optional.empty();
		}
		List<JpaUserQualificationEntity> rows = qualifications.findByUserIdOrderById(userId);
		return Optional.of(mapper.toDomain(profile.get(), rows));
	}

	@Override
	public void delete(Long userId) {
		qualifications.deleteByUserId(userId);
		profiles.deleteById(userId);
	}

	@Override
	public void save(Profile profile) {
		profiles.save(mapper.toEntity(profile));

		// Remove the old qualifications, then add the new ones.
		qualifications.deleteByUserId(profile.userId());
		for (Qualification qualification : profile.qualifications()) {
			qualifications.save(mapper.toEntity(profile.userId(), qualification));
		}
	}
}
