package com.jobalert.server.adapter.out.repository;

import com.jobalert.server.adapter.out.repository.entity.JpaJobEntity;
import java.time.LocalDate;
import java.util.List;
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
}
