package com.jobalert.server.adapter.out.repository;

import com.jobalert.server.adapter.out.repository.entity.JpaJobEntity;
import com.jobalert.server.domain.model.JobStatus;
import com.jobalert.server.domain.model.QualificationLevel;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface JobJpaRepository extends JpaRepository<JpaJobEntity, Long> {

	@Query("""
			SELECT job FROM JpaJobEntity job
			WHERE job.status = com.jobalert.server.domain.model.JobStatus.PUBLISHED
			AND (job.applyEnd IS NULL OR job.applyEnd >= :today)
			""")
	List<JpaJobEntity> findOpen(LocalDate today);

	@Query("""
			SELECT job FROM JpaJobEntity job
			WHERE job.status <> com.jobalert.server.domain.model.JobStatus.DRAFT
			AND job.applyEnd < :today
			""")
	List<JpaJobEntity> findPastLastDate(LocalDate today);

	/** Newest first. A null status means any. The levels are used only when anyLevel is false. */
	@Query("""
			SELECT job FROM JpaJobEntity job
			WHERE (:status IS NULL OR job.status = :status)
			AND (:anyLevel = TRUE OR EXISTS (
				SELECT needed.id FROM JpaPostQualificationEntity needed
				WHERE needed.post.job = job
				AND needed.level IN :levels))
			ORDER BY job.id DESC
			""")
	Page<JpaJobEntity> findPage(JobStatus status, boolean anyLevel, List<QualificationLevel> levels,
			Pageable pageable);

	boolean existsByOrganisationIgnoreCaseAndAdvtNoIgnoreCase(String organisation, String advtNo);

	boolean existsByOrganisationIgnoreCaseAndAdvtNoIgnoreCaseAndIdNot(String organisation, String advtNo, Long id);
}
