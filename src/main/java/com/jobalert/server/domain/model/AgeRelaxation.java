package com.jobalert.server.domain.model;

/** Extra years on the maximum age of a post for one group. */
public record AgeRelaxation(AgeRelaxationGroup appliesTo, int extraYears) {
}
