package com.jobalert.server.adapter.out.repository.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;

/** A row of the user_jobs table. It means the student applied for the job. */
@Entity
@Table(name = "user_jobs")
public class JpaUserJobEntity {

	@EmbeddedId
	private UserJobId id;

	@Column(nullable = false, updatable = false)
	private Instant appliedAt;

	protected JpaUserJobEntity() {
	}

	public JpaUserJobEntity(UserJobId id, Instant appliedAt) {
		this.id = id;
		this.appliedAt = appliedAt;
	}

	public UserJobId getId() {
		return id;
	}

	public Instant getAppliedAt() {
		return appliedAt;
	}
}
