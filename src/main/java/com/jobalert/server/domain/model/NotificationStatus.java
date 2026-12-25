package com.jobalert.server.domain.model;

/** What happened to one message to one student. */
public enum NotificationStatus {
	QUEUED,
	SENT,
	DELIVERED,
	READ,
	FAILED,
	SKIPPED
}
