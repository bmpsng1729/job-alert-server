package com.jobalert.server.adapter.in.web.dto;

import java.util.List;

/** The text of the letter on the home page. */
public record LetterResponse(String message, List<String> shayari) {
}
