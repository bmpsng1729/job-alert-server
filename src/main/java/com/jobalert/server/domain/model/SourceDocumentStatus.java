package com.jobalert.server.domain.model;

/** How far a fetched notification file has been processed. */
public enum SourceDocumentStatus {
	FETCHED,
	EXTRACTED,
	APPROVED,
	REJECTED
}
