package com.jobalert.server.adapter.out.repository.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** The primary key of the user_jobs table. */
@Embeddable
public record UserJobId(
		@Column(nullable = false) Long userId,
		@Column(nullable = false) Long jobId) {
}
