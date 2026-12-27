package com.jobalert.server.domain.model;

/** Which students to list. A null value means any. The level is the highest completed qualification. */
public record StudentFilter(QualificationLevel level, String stateCode, Category category, Gender gender) {
}
