package com.jobalert.server.domain.model;

/** The application fee, in rupees, for one group of students. */
public record JobFee(FeeCategory category, FeeGender gender, int amount) {
}
