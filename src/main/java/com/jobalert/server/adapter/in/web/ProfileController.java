package com.jobalert.server.adapter.in.web;

import com.jobalert.server.adapter.in.web.dto.ProfileResponse;
import com.jobalert.server.adapter.in.web.dto.UpdateProfileRequest;
import com.jobalert.server.domain.model.Profile;
import com.jobalert.server.domain.model.User;
import com.jobalert.server.service.port.in.ProfileUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Optional;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/me/profile")
@Tag(name = "Profile", description = "The signed-in student's details and qualifications.")
public class ProfileController {

	private final ProfileUseCase profileUseCase;

	public ProfileController(ProfileUseCase profileUseCase) {
		this.profileUseCase = profileUseCase;
	}

	@GetMapping
	@Operation(summary = "Get the profile and qualifications",
			description = "Before the first save, every field is null and qualifications is empty.")
	public ProfileResponse getProfile(@AuthenticationPrincipal User user) {
		Optional<Profile> profile = profileUseCase.get(user.getId());
		if (profile.isEmpty()) {
			return ProfileResponse.empty();
		}
		return ProfileResponse.of(profile.get());
	}

	@PutMapping
	@Operation(summary = "Save the profile and all qualifications",
			description = "Send the whole profile. The qualifications replace the saved ones. "
					+ "The student must first agree to the profile consent (PUT /me/consents).")
	public ProfileResponse updateProfile(@AuthenticationPrincipal User user,
			@Valid @RequestBody UpdateProfileRequest request) {
		Profile profile = profileUseCase.update(request.toCommand(user.getId()));
		return ProfileResponse.of(profile);
	}
}
