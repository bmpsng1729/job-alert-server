package com.jobalert.server.adapter.in.web.dto;

import java.time.Instant;

/** One choice. noticeVersion and grantedAt are null when consent is not given. */
public record ConsentChoice(boolean granted, String noticeVersion, Instant grantedAt) {
}
