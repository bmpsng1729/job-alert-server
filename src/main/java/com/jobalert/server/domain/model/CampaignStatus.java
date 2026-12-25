package com.jobalert.server.domain.model;

/** The stage a campaign is at. */
public enum CampaignStatus {
	DRAFT,
	QUEUED,
	SENDING,
	DONE,
	CANCELLED
}
