package com.jobalert.server.domain.model;

import java.math.BigDecimal;

/** One qualification that a post accepts. A null discipline means any, a null percentage means no minimum. */
public record PostQualification(QualificationLevel level, String discipline, BigDecimal minPercentage) {
}
