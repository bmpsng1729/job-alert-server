package com.jobalert.server.adapter.in.web;

import com.jobalert.server.adapter.in.web.dto.QualificationDto;
import com.jobalert.server.domain.model.QualificationLevel;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Checks the URL values that both admin lists use. */
final class AdminParameters {

	private static final int LAST_PAGE = 100_000;

	private AdminParameters() {
	}

	static void checkPage(int page) {
		if (page < 0 || page > LAST_PAGE) {
			throw badRequest("page must be between 0 and " + LAST_PAGE);
		}
	}

	/** Returns null, which means any level, if the text is missing or empty. */
	static QualificationLevel textToLevel(String text) {
		if (text == null || text.isEmpty()) {
			return null;
		}
		try {
			return QualificationDto.textToLevel(text);
		} catch (IllegalArgumentException e) {
			throw badRequest("level must be 10TH, 12TH, ITI, DIPLOMA, UG, PG or PHD");
		}
	}

	private static ResponseStatusException badRequest(String message) {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
	}
}
