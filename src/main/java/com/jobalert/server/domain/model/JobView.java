package com.jobalert.server.domain.model;

/** The three lists on the My jobs page. */
public enum JobView {
	/** Not applied yet, and the last date has not passed. */
	TODO,
	APPLIED,
	/** Not applied, and the last date has passed. */
	MISSED
}
