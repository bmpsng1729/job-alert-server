package com.jobalert.server.domain.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** The details of a student that are matched with jobs. */
public record Profile(Long userId, LocalDate dob, Gender gender, Category category, String stateCode,
		String district, boolean pwbd, boolean exServiceman, List<Qualification> qualifications,
		Instant updatedAt) {
}
