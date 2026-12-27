package com.jobalert.server.adapter.out.repository;

import com.jobalert.server.adapter.out.repository.entity.JpaUserEntity;
import com.jobalert.server.domain.model.Category;
import com.jobalert.server.domain.model.Gender;
import com.jobalert.server.domain.model.QualificationLevel;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface UserJpaRepository extends JpaRepository<JpaUserEntity, Long> {

	/** Locks the user row until the transaction ends. Plain SQL, because TiDB refuses the "for update of" that @Lock adds. */
	@Query(value = "SELECT * FROM users WHERE id = :id FOR UPDATE", nativeQuery = true)
	Optional<JpaUserEntity> findWithLockById(Long id);

	Optional<JpaUserEntity> findByGoogleSub(String googleSub);

	/** session_version is not in JpaUserEntity, so saving a user can never put back an old number. */
	@Query(value = "SELECT session_version FROM users WHERE id = :id", nativeQuery = true)
	Optional<Integer> findSessionVersion(Long id);

	@Modifying
	@Transactional
	@Query(value = "UPDATE users SET session_version = session_version + 1 WHERE id = :id", nativeQuery = true)
	void raiseSessionVersion(Long id);

	/**
	 * Finds users with a profile and an active profile consent, newest first. A null value means any.
	 * With a level, the student must have completed it and none of the higher levels.
	 */
	@Query("""
			SELECT student FROM JpaUserEntity student
			JOIN JpaUserProfileEntity profile ON profile.userId = student.id
			WHERE (:stateCode IS NULL OR profile.stateCode = :stateCode)
			AND (:category IS NULL OR profile.category = :category)
			AND (:gender IS NULL OR profile.gender = :gender)
			AND EXISTS (
				SELECT consent.id FROM JpaConsentEntity consent
				WHERE consent.userId = student.id
				AND consent.purpose = com.jobalert.server.domain.model.ConsentPurpose.PROFILE
				AND consent.withdrawnAt IS NULL)
			AND (:level IS NULL OR EXISTS (
				SELECT owned.id FROM JpaUserQualificationEntity owned
				WHERE owned.userId = student.id
				AND owned.status = com.jobalert.server.domain.model.QualificationStatus.COMPLETED
				AND owned.level = :level))
			AND NOT EXISTS (
				SELECT higher.id FROM JpaUserQualificationEntity higher
				WHERE higher.userId = student.id
				AND higher.status = com.jobalert.server.domain.model.QualificationStatus.COMPLETED
				AND higher.level IN :higherLevels)
			ORDER BY student.id DESC
			""")
	Page<JpaUserEntity> findStudents(QualificationLevel level, List<QualificationLevel> higherLevels,
			String stateCode, Category category, Gender gender, Pageable pageable);
}
