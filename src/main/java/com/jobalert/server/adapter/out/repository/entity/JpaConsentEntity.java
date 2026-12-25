package com.jobalert.server.adapter.out.repository.entity;

import com.jobalert.server.domain.model.ConsentPurpose;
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

/** A row of the consents table. Only the withdrawal date may change later. */
@Entity
@Table(name = "consents")
public class JpaConsentEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, updatable = false)
	private Long userId;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, updatable = false)
	private ConsentPurpose purpose;

	@Column(nullable = false, updatable = false)
	private String noticeVersion;

	@Column(nullable = false, updatable = false)
	private Instant grantedAt;

	private Instant withdrawnAt;

	protected JpaConsentEntity() {
	}

	public JpaConsentEntity(Long id, Long userId, ConsentPurpose purpose, String noticeVersion, Instant grantedAt,
			Instant withdrawnAt) {
		this.id = id;
		this.userId = userId;
		this.purpose = purpose;
		this.noticeVersion = noticeVersion;
		this.grantedAt = grantedAt;
		this.withdrawnAt = withdrawnAt;
	}

	public Long getId() {
		return id;
	}

	public Long getUserId() {
		return userId;
	}

	public ConsentPurpose getPurpose() {
		return purpose;
	}

	public String getNoticeVersion() {
		return noticeVersion;
	}

	public Instant getGrantedAt() {
		return grantedAt;
	}

	public Instant getWithdrawnAt() {
		return withdrawnAt;
	}
}
