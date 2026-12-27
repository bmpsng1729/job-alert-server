package com.jobalert.server.adapter.out.repository;

import com.jobalert.server.adapter.out.repository.entity.JpaUserEntity;
import com.jobalert.server.adapter.out.repository.entity.JpaUserProfileEntity;
import com.jobalert.server.adapter.out.repository.entity.JpaUserQualificationEntity;
import com.jobalert.server.adapter.out.repository.mapper.ProfileEntityMapper;
import com.jobalert.server.adapter.out.repository.mapper.UserEntityMapper;
import com.jobalert.server.domain.model.QualificationLevel;
import com.jobalert.server.domain.model.Student;
import com.jobalert.server.domain.model.StudentFilter;
import com.jobalert.server.domain.model.StudentPage;
import com.jobalert.server.domain.policy.QualificationPolicy;
import com.jobalert.server.service.port.out.StudentRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
class StudentRepositoryAdapter implements StudentRepository {

	private final UserJpaRepository users;
	private final ProfileJpaRepository profiles;
	private final QualificationJpaRepository qualifications;
	private final UserEntityMapper userMapper;
	private final ProfileEntityMapper profileMapper;

	StudentRepositoryAdapter(UserJpaRepository users, ProfileJpaRepository profiles,
			QualificationJpaRepository qualifications, UserEntityMapper userMapper,
			ProfileEntityMapper profileMapper) {
		this.users = users;
		this.profiles = profiles;
		this.qualifications = qualifications;
		this.userMapper = userMapper;
		this.profileMapper = profileMapper;
	}

	@Override
	public StudentPage findPage(StudentFilter filter, int page, int size) {
		// Step 1: find the users on this page.
		List<QualificationLevel> higherLevels = List.of();
		if (filter.level() != null) {
			higherLevels = QualificationPolicy.findHigherLevels(filter.level());
		}
		Page<JpaUserEntity> result = users.findStudents(filter.level(), higherLevels, filter.stateCode(),
				filter.category(), filter.gender(), PageRequest.of(page, size));

		// Step 2: load the profiles and qualifications of all of them together.
		List<Long> userIds = new ArrayList<>();
		for (JpaUserEntity user : result.getContent()) {
			userIds.add(user.getId());
		}
		List<JpaUserProfileEntity> profileRows = profiles.findAllById(userIds);
		List<JpaUserQualificationEntity> qualificationRows = qualifications.findByUserIdInOrderById(userIds);

		// Step 3: put each student together.
		List<Student> students = new ArrayList<>();
		for (JpaUserEntity user : result.getContent()) {
			students.add(toStudent(user, profileRows, qualificationRows));
		}
		return new StudentPage(students, page, size, result.getTotalElements(), result.getTotalPages());
	}

	private Student toStudent(JpaUserEntity user, List<JpaUserProfileEntity> profileRows,
			List<JpaUserQualificationEntity> qualificationRows) {
		List<JpaUserQualificationEntity> ownQualifications = new ArrayList<>();
		for (JpaUserQualificationEntity row : qualificationRows) {
			if (row.getUserId().equals(user.getId())) {
				ownQualifications.add(row);
			}
		}
		for (JpaUserProfileEntity profile : profileRows) {
			if (profile.getUserId().equals(user.getId())) {
				return new Student(userMapper.toDomain(user), profileMapper.toDomain(profile, ownQualifications));
			}
		}
		throw new IllegalStateException("User " + user.getId() + " has no profile");
	}
}
