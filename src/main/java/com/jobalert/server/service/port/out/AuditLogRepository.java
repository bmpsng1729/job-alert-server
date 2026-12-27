package com.jobalert.server.service.port.out;

import com.jobalert.server.domain.model.AuditAction;

public interface AuditLogRepository {

	/** Records what an admin did. The entity ID is null when the action covers more than one row. */
	void save(Long adminId, AuditAction action, String entity, Long entityId);
}
