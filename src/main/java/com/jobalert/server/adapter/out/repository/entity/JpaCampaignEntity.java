package com.jobalert.server.adapter.out.repository.entity;

import com.jobalert.server.domain.model.CampaignStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A row of the campaigns table. {@code audienceFilter} is JSON text. */
@Entity
@Table(name = "campaigns")
public class JpaCampaignEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private Long jobId;

	@Column(nullable = false, updatable = false)
	private Long createdBy;

	@JdbcTypeCode(SqlTypes.JSON)
	private String audienceFilter;

	private Instant scheduledAt;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false)
	private CampaignStatus status;

	protected JpaCampaignEntity() {
	}

	public JpaCampaignEntity(Long id, Long jobId, Long createdBy, String audienceFilter, Instant scheduledAt,
			CampaignStatus status) {
		this.id = id;
		this.jobId = jobId;
		this.createdBy = createdBy;
		this.audienceFilter = audienceFilter;
		this.scheduledAt = scheduledAt;
		this.status = status;
	}

	public Long getId() {
		return id;
	}

	public Long getJobId() {
		return jobId;
	}

	public Long getCreatedBy() {
		return createdBy;
	}

	public String getAudienceFilter() {
		return audienceFilter;
	}

	public Instant getScheduledAt() {
		return scheduledAt;
	}

	public CampaignStatus getStatus() {
		return status;
	}
}
