package com.jobalert.server.adapter.out.repository;

import com.jobalert.server.adapter.out.repository.entity.JpaAuditLogEntity;
import com.jobalert.server.domain.model.AuditAction;
import com.jobalert.server.service.port.out.AuditLogRepository;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
class AuditLogRepositoryAdapter implements AuditLogRepository {

	private final AuditLogJpaRepository auditLogs;

	AuditLogRepositoryAdapter(AuditLogJpaRepository auditLogs) {
		this.auditLogs = auditLogs;
	}

	@Override
	public void save(Long adminId, AuditAction action, String entity, Long entityId) {
		auditLogs.save(new JpaAuditLogEntity(null, adminId, action.name(), entity, entityId, Instant.now()));
	}
}
