package com.jobalert.server.domain.model;

/** How many jobs are in each of the student's lists. */
public record JobCounts(int todo, int applied, int missed) {
}
