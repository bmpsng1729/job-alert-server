package com.jobalert.server.domain.model;

/** What an admin did. Stored in the audit log. */
public enum AuditAction {
	CREATE_JOB,
	UPDATE_JOB,
	DELETE_JOB,
	VIEW_STUDENTS
}
