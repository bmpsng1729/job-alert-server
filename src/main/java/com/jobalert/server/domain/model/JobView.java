package com.jobalert.server.domain.model;

/** The lists of a student's jobs. */
public enum JobView {
	/** The TODO jobs first, then the APPLIED jobs. */
	ALL,
	/** Not applied yet, and the last date has not passed. */
	TODO,
	APPLIED,
	/** Not applied, and the last date has passed. */
	MISSED
}
