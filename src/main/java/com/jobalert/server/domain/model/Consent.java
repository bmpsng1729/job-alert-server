package com.jobalert.server.domain.model;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** One time a student agreed to a purpose. It is active until withdrawn, and then kept as history. */
public record Consent(Long id, Long userId, ConsentPurpose purpose, String noticeVersion, Instant grantedAt,
		Instant withdrawnAt) {

	/** A new consent has no ID until it is saved. */
	public static Consent grant(Long userId, ConsentPurpose purpose, String noticeVersion) {
		return new Consent(null, userId, purpose, noticeVersion, now(), null);
	}

	public Consent withdraw() {
		return new Consent(id, userId, purpose, noticeVersion, grantedAt, now());
	}

	/** The database stores microseconds. */
	private static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}
}
