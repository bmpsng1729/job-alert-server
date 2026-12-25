package com.jobalert.server.adapter.out.repository.entity;

import com.jobalert.server.domain.model.Channel;
import com.jobalert.server.domain.model.NotificationStatus;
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

/** A row of the notifications table. */
@Entity
@Table(name = "notifications")
public class JpaNotificationEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, updatable = false)
	private Long campaignId;

	@Column(nullable = false, updatable = false)
	private Long userId;

	@Column(nullable = false)
	private Long templateId;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, updatable = false)
	private Channel channel;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false)
	private NotificationStatus status;

	private String providerMessageId;

	@JdbcTypeCode(SqlTypes.LONGVARCHAR)
	private String error;

	@Column(nullable = false)
	private int attempts;

	private Instant sentAt;

	protected JpaNotificationEntity() {
	}

	public JpaNotificationEntity(Long id, Long campaignId, Long userId, Long templateId, Channel channel,
			NotificationStatus status, String providerMessageId, String error, int attempts, Instant sentAt) {
		this.id = id;
		this.campaignId = campaignId;
		this.userId = userId;
		this.templateId = templateId;
		this.channel = channel;
		this.status = status;
		this.providerMessageId = providerMessageId;
		this.error = error;
		this.attempts = attempts;
		this.sentAt = sentAt;
	}

	public Long getId() {
		return id;
	}

	public Long getCampaignId() {
		return campaignId;
	}

	public Long getUserId() {
		return userId;
	}

	public Long getTemplateId() {
		return templateId;
	}

	public Channel getChannel() {
		return channel;
	}

	public NotificationStatus getStatus() {
		return status;
	}

	public String getProviderMessageId() {
		return providerMessageId;
	}

	public String getError() {
		return error;
	}

	public int getAttempts() {
		return attempts;
	}

	public Instant getSentAt() {
		return sentAt;
	}
}
