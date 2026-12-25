package com.jobalert.server.service.command;

import com.jobalert.server.domain.model.Category;
import com.jobalert.server.domain.model.Gender;
import com.jobalert.server.domain.model.Qualification;
import java.time.LocalDate;
import java.util.List;

/** The whole profile. The qualifications replace the ones saved before. */
public record UpdateProfileCommand(Long userId, LocalDate dob, Gender gender, Category category, String stateCode,
		String district, boolean pwbd, boolean exServiceman, List<Qualification> qualifications) {
}
