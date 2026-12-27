package com.jobalert.server.adapter.in.web;

import com.jobalert.server.adapter.in.web.dto.LetterResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Gives the home page its letter text. Change the text with LETTER_MESSAGE and LETTER_SHAYARI. */
@RestController
@Tag(name = "Letter")
public class LetterController {

	private final String message;
	private final String shayari;

	public LetterController(@Value("${app.letter.message}") String message,
			@Value("${app.letter.shayari}") String shayari) {
		this.message = message;
		this.shayari = shayari;
	}

	@GetMapping("/letter")
	@Operation(summary = "The message and shayari in the letter on the home page. No login needed")
	public LetterResponse letter() {
		// The setting has a | between two lines of the shayari
		List<String> lines = new ArrayList<>();
		for (String line : shayari.split("\\|")) {
			if (!line.isBlank()) {
				lines.add(line.trim());
			}
		}
		return new LetterResponse(message.trim(), lines);
	}
}
