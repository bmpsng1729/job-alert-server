package com.jobalert.server.adapter.out.repository.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** A row of the audit_logs table. It never changes once written. */
@Entity
@Table(name = "audit_logs")
public class JpaAuditLogEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, updatable = false)
	private Long adminId;

	@Column(nullable = false, updatable = false)
	private String action;

	@Column(nullable = false, updatable = false)
	private String entity;

	@Column(updatable = false)
	private Long entityId;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	protected JpaAuditLogEntity() {
	}

	public JpaAuditLogEntity(Long id, Long adminId, String action, String entity, Long entityId, Instant createdAt) {
		this.id = id;
		this.adminId = adminId;
		this.action = action;
		this.entity = entity;
		this.entityId = entityId;
		this.createdAt = createdAt;
	}

	public Long getId() {
		return id;
	}

	public Long getAdminId() {
		return adminId;
	}

	public String getAction() {
		return action;
	}

	public String getEntity() {
		return entity;
	}

	public Long getEntityId() {
		return entityId;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
