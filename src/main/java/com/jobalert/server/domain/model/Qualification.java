package com.jobalert.server.domain.model;

import java.math.BigDecimal;

/** One qualification of a student. Only the level and the status are always known; the rest can be null. */
public record Qualification(QualificationLevel level, String discipline, String institution, Integer passingYear,
		BigDecimal percentage, QualificationStatus status) {
}
